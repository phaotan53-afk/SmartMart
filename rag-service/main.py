import os
from pathlib import Path
from typing import List
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, ConfigDict, Field
import chromadb
from chromadb.utils import embedding_functions
from google import genai
from dotenv import load_dotenv

ROOT = Path(__file__).resolve().parent
load_dotenv(ROOT / ".env")
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")
if not GEMINI_API_KEY or not GEMINI_API_KEY.strip():
    raise RuntimeError("Chưa cấu hình GEMINI_API_KEY.")

GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-3.5-flash-lite")
CHROMA_PATH = os.getenv("CHROMA_PATH", str(ROOT / "chroma_db"))

# 2. Khởi tạo FastAPI
app = FastAPI(title="SmartMart RAG Service", description="AI Chatbot Backend for SmartMart")

# 3. Khởi tạo ChromaDB và Mô hình Embedding
print("Đang khởi động ChromaDB...")
chroma_client = chromadb.PersistentClient(path=CHROMA_PATH)
sentence_transformer_ef = embedding_functions.SentenceTransformerEmbeddingFunction(
    model_name="paraphrase-multilingual-MiniLM-L12-v2"
)
try:
    collection = chroma_client.get_collection(
        name="smartmart_products",
        embedding_function=sentence_transformer_ef
    )
except Exception:
    raise RuntimeError("Không tìm thấy dữ liệu trong ChromaDB. Vui lòng chạy file ingest.py trước!")


# --- Các Models Pydantic cho API ---
class ChatRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)
    question: str = Field(min_length=1, max_length=4000)
    top_k: int = Field(default=5, ge=1, le=10)


class SourceDocument(BaseModel):
    product_id: int
    product_name: str
    score: float
    snippet: str


class ChatResponse(BaseModel):
    answer: str
    sources: List[SourceDocument]


# --- Cấu hình Prompt cho Gemini ---
SYSTEM_PROMPT = """Bạn là trợ lý ảo thân thiện của siêu thị SmartMart.
Nhiệm vụ của bạn là tư vấn mua sắm, gợi ý món ăn, nguyên liệu dựa trên danh sách sản phẩm siêu thị đang có.
Hãy trả lời ngắn gọn, tự nhiên, lịch sự bằng tiếng Việt.
TUYỆT ĐỐI KHÔNG BỊA ĐẶT sản phẩm không có trong danh sách được cung cấp. Nếu khách hỏi sản phẩm không có trong danh sách, hãy nói siêu thị hiện chưa có hoặc gợi ý sản phẩm gần giống nhất trong danh sách.

Dưới đây là các sản phẩm hiện có trong siêu thị phù hợp với câu hỏi của khách (Kèm giá và SKU):
{context}

Câu hỏi của khách hàng: {question}"""


@app.get("/")
def read_root():
    return {"message": "Welcome to SmartMart RAG Service. API is running!"}


@app.post("/api/rag/chat", response_model=ChatResponse)
def ask_question(request: ChatRequest):
    try:
        # Bước 1: Retrieval (Truy xuất Top-K sản phẩm từ ChromaDB)
        results = collection.query(
            query_texts=[request.question],
            n_results=request.top_k
        )

        # Nếu không tìm thấy gì
        if not results['documents'][0]:
            return ChatResponse(
                answer="Xin lỗi, hiện tại tôi không tìm thấy thông tin sản phẩm nào phù hợp với yêu cầu của bạn.",
                sources=[]
            )

        # Bước 2: Augmented (Xây dựng ngữ cảnh và trích xuất nguồn)
        context_lines = []
        sources = []

        docs = results['documents'][0]
        metadatas = results['metadatas'][0]
        distances = results['distances'][0] # Khoảng cách L2 (Càng nhỏ càng giống)

        for i in range(len(docs)):
            doc = docs[i]
            meta = metadatas[i]
            # Convert khoảng cách L2 thành độ chính xác (Similarity Score)
            similarity = 1.0 / (1.0 + distances[i])

            context_lines.append(f"- {doc}")

            sources.append(SourceDocument(
                product_id=meta['product_id'],
                product_name=meta['product_name'],
                score=round(similarity, 4),
                snippet=f"Giá: {meta['price']}đ - Danh mục: {meta['category']}"
            ))

        context_str = "\n".join(context_lines)

        # Bước 3: Generation (Gọi Gemini API sinh câu trả lời)
        final_prompt = SYSTEM_PROMPT.format(
            context=context_str,
            question=request.question
        )

        with genai.Client(api_key=GEMINI_API_KEY) as client:
            response = client.models.generate_content(model=GEMINI_MODEL, contents=final_prompt)
            ai_answer = (response.text or "").strip()
            if not ai_answer:
                raise ValueError("Phản hồi trống")

        return ChatResponse(
            answer=ai_answer,
            sources=sources
        )

    except Exception:
        # Lỗi từ SDK có thể chứa thông tin xác thực hoặc nội dung khách gửi.
        raise HTTPException(status_code=502, detail="Trợ lý tạm thời không khả dụng.") from None


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="127.0.0.1", port=int(os.getenv("RAG_PORT", "8001")))
