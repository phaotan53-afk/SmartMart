import pyodbc
import chromadb
from chromadb.utils import embedding_functions
from dotenv import load_dotenv
import os

# 1. Tải cấu hình từ .env
load_dotenv()

DB_SERVER = os.getenv("DB_SERVER", "localhost,1433")
DB_NAME = os.getenv("DB_NAME", "SmartMart")
DB_USER = os.getenv("DB_USER", "sa")
DB_PASS = os.getenv("DB_PASS", "MatKhauCuaBan@123")

def get_db_connection():
    """Tạo kết nối đến SQL Server"""
    conn_str = (
        "DRIVER={ODBC Driver 17 for SQL Server};"
        f"SERVER={DB_SERVER};"
        f"DATABASE={DB_NAME};"
        f"UID={DB_USER};"
        f"PWD={DB_PASS};"
        "Encrypt=yes;"
        "TrustServerCertificate=yes;"
    )
    return pyodbc.connect(conn_str)

def fetch_products():
    """Truy vấn danh sách sản phẩm từ SQL Server"""
    conn = get_db_connection()
    cursor = conn.cursor()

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

    cursor.execute(query)
    columns = [column[0] for column in cursor.description]
    products = []

    for row in cursor.fetchall():
        products.append(dict(zip(columns, row)))

    conn.close()
    return products

def ingest_to_chromadb():
    """Tạo Vector và lưu vào ChromaDB"""
    print("Đang khởi tạo ChromaDB và tải mô hình Embedding...")

    # Khởi tạo ChromaDB lưu trữ cục bộ (trong thư mục chroma_db)
    chroma_client = chromadb.PersistentClient(path="./chroma_db")

    # Sử dụng mô hình đa ngôn ngữ siêu nhẹ
    sentence_transformer_ef = embedding_functions.SentenceTransformerEmbeddingFunction(
        model_name="paraphrase-multilingual-MiniLM-L12-v2"
    )

    # Tạo hoặc lấy collection
    collection = chroma_client.get_or_create_collection(
        name="smartmart_products",
        embedding_function=sentence_transformer_ef
    )

    # Xóa dữ liệu cũ (nếu có) để nạp lại từ đầu
    if collection.count() > 0:
        print("Xóa dữ liệu cũ trong ChromaDB...")
        collection.delete(where={})

    print("Đang truy xuất sản phẩm từ SQL Server...")
    products = fetch_products()

    if not products:
        print("Không tìm thấy sản phẩm nào đang kinh doanh!")
        return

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
    collection.add(
        documents=documents,
        metadatas=metadatas,
        ids=ids
    )

    print("Hoàn tất! Đã nạp thành công dữ liệu sản phẩm vào ChromaDB.")

if __name__ == "__main__":
    try:
        ingest_to_chromadb()
    except Exception as e:
        print(f"Có lỗi xảy ra: {e}")
