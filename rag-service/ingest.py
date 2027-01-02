from contextlib import closing
import pyodbc
import chromadb
from chromadb.utils import embedding_functions
from dotenv import load_dotenv
import os
from pathlib import Path

# 1. Tải cấu hình từ .env
ROOT = Path(__file__).resolve().parent
load_dotenv(ROOT / ".env")
CHROMA_PATH = os.getenv("CHROMA_PATH", str(ROOT / "chroma_db"))

DB_SERVER = os.getenv("DB_SERVER", "localhost,1433")
DB_NAME = os.getenv("DB_NAME", "SmartMart")
DB_USER = os.getenv("DB_USER") or os.getenv("DB_USERNAME")
DB_PASS = os.getenv("DB_PASS") or os.getenv("DB_PASSWORD")

def get_db_connection():
    """Tạo kết nối đến SQL Server"""
    if not DB_USER or not DB_PASS:
        raise RuntimeError("Chưa cấu hình tài khoản SQL Server.")
    conn_str = (
        "DRIVER={ODBC Driver 17 for SQL Server};"
        f"SERVER={DB_SERVER};"
        f"DATABASE={DB_NAME};"
        f"UID={DB_USER};"
        "PWD={" + DB_PASS.replace("}", "}}") + "};"
        "Encrypt=yes;"
        "TrustServerCertificate=yes;"
    )
    return pyodbc.connect(conn_str)

def fetch_products():
    """Truy vấn danh sách sản phẩm từ SQL Server"""

    # Lấy thông tin sản phẩm đang kinh doanh kèm tên danh mục
    query = """
    SELECT
        p.ProductID,
        p.ProductName,
        p.Price,
        p.Description,
        p.SKU,
        p.Unit,
        c.CategoryName
    FROM Products p
    LEFT JOIN Categories c ON p.CategoryID = c.CategoryID
    WHERE p.IsActive = 1
    """

    with closing(get_db_connection()) as conn, closing(conn.cursor()) as cursor:
        cursor.execute(query)
        columns = [column[0] for column in cursor.description]
        return [dict(zip(columns, row)) for row in cursor.fetchall()]

def ingest_to_chromadb():
    """Tạo Vector và lưu vào ChromaDB"""
    print("Đang khởi tạo ChromaDB và tải mô hình Embedding...")

    # Khởi tạo ChromaDB lưu trữ cục bộ (trong thư mục chroma_db)
    chroma_client = chromadb.PersistentClient(path=CHROMA_PATH)

    # Sử dụng mô hình đa ngôn ngữ siêu nhẹ
    sentence_transformer_ef = embedding_functions.SentenceTransformerEmbeddingFunction(
        model_name="paraphrase-multilingual-MiniLM-L12-v2"
    )

    # Tạo hoặc lấy collection
    collection = chroma_client.get_or_create_collection(
        name="smartmart_products",
        embedding_function=sentence_transformer_ef
    )

    print("Đang truy xuất sản phẩm từ SQL Server...")
    products = fetch_products()

    sync_products(collection, products)


def sync_products(collection, products):
    """Đồng bộ ảnh chụp SQL đã đọc thành công, kể cả khi mọi mặt hàng đã ngừng bán."""

    documents = []
    metadatas = []
    ids = []

    print(f"Bắt đầu xử lý {len(products)} sản phẩm...")
    for prod in products:
        # 1. Tạo chuỗi văn bản (Document) thật tự nhiên để Embedding
        # Kết hợp Tên, Danh mục, Giá, Mô tả để AI dễ hiểu ngữ cảnh
        category = prod['CategoryName'] if prod['CategoryName'] else 'Khác'
        desc = prod['Description'] if prod['Description'] else 'Không có mô tả'

        doc_text = f"Sản phẩm {prod['ProductName']} thuộc danh mục {category}. " \
                   f"Giá bán: {prod['Price']}đ / {prod['Unit']}. " \
                   f"Mô tả: {desc}. " \
                   f"Mã tra cứu SKU: {prod['SKU']}."

        documents.append(doc_text)

        # 2. Lưu siêu dữ liệu (Metadata) để sau này lọc hoặc trả về App
        metadatas.append({
            "product_id": prod['ProductID'],
            "product_name": prod['ProductName'],
            "price": float(prod['Price']),
            "category": category,
            "sku": prod['SKU']
        })

        # 3. ID bắt buộc là chuỗi
        ids.append(str(prod['ProductID']))

    # Thực hiện nạp vào Vector Database
    print("Đang tạo Vector và lưu vào Database (có thể mất vài phút lần đầu tải mô hình)...")
    if ids:
        collection.upsert(documents=documents, metadatas=metadatas, ids=ids)

    # Chỉ loại các sản phẩm cũ sau khi đã cập nhật thành công dữ liệu mới.
    outdated = set(collection.get(include=[])["ids"]) - set(ids)
    if outdated:
        collection.delete(ids=sorted(outdated))

    print("Hoàn tất! Đã nạp thành công dữ liệu sản phẩm vào ChromaDB.")

if __name__ == "__main__":
    try:
        ingest_to_chromadb()
    except Exception as error:
        raise SystemExit(f"Không thể cập nhật sản phẩm ({type(error).__name__}).") from None
