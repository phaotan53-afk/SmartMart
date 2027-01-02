"""Kiểm thử hợp đồng HTTP và đồng bộ danh mục, không cần mạng hoặc tài khoản SQL."""
import os
import unittest
from unittest.mock import MagicMock, patch
from uuid import uuid4

from fastapi.testclient import TestClient

from ingest import sync_products


class CatalogSyncTest(unittest.TestCase):
    def setUp(self):
        self.collection = MagicMock()
        self.collection.get.return_value = {"ids": ["7", "8"]}
        self.product = dict(ProductID=7, ProductName="Sữa", Price=32000,
                            CategoryName=None, Description=None, Unit="hộp", SKU="TEST002")

    def test_only_remove_stale_ids(self):
        sync_products(self.collection, [self.product])
        args = self.collection.upsert.call_args.kwargs
        self.assertEqual(["7"], args["ids"])
        self.assertIn("TEST002", args["documents"][0])
        self.assertEqual("Khác", args["metadatas"][0]["category"])
        self.collection.delete.assert_called_once_with(ids=["8"])

    def test_empty_catalog_removes_last_products(self):
        sync_products(self.collection, [])
        self.collection.upsert.assert_not_called()
        self.collection.delete.assert_called_once_with(ids=["7", "8"])

    def test_failed_upsert_preserves_old_index(self):
        self.collection.upsert.side_effect = RuntimeError()
        with self.assertRaises(RuntimeError):
            sync_products(self.collection, [self.product])
        self.collection.delete.assert_not_called()


class ChatApiTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with (
            patch.dict(os.environ, GEMINI_API_KEY=uuid4().hex),
            patch("chromadb.PersistentClient"),
            patch("chromadb.utils.embedding_functions.SentenceTransformerEmbeddingFunction"),
        ):
            import main
        cls.module = main
        cls.client = TestClient(main.app)

    def setUp(self):
        self.catalog = MagicMock()
        self.catalog.query.return_value = {
            "documents": [["Sữa 32000đ TEST002"]],
            "metadatas": [[dict(product_id=7, product_name="Sữa", price=32000, category="Đồ uống")]],
            "distances": [[0.25]],
        }
        self.enterContext(patch.object(self.module, "collection", self.catalog))
        self.gemini = self.enterContext(patch.object(self.module.genai, "Client"))
        self.generate = self.gemini.return_value.__enter__.return_value.models.generate_content
        self.generate.return_value.text = " Sữa giá 32.000 đồng. "

    def ask(self, question="Sữa", limit=3):
        return self.client.post("/api/rag/chat", json={"question": question, "top_k": limit})

    def test_answer_includes_retrieved_context_and_android_fields(self):
        response = self.ask(" Sữa ")
        self.assertEqual(200, response.status_code)
        self.catalog.query.assert_called_once_with(query_texts=["Sữa"], n_results=3)
        self.assertIn("TEST002", self.generate.call_args.kwargs["contents"])
        self.assertEqual("Sữa giá 32.000 đồng.", response.json()["answer"])
        source, = response.json()["sources"]
        self.assertEqual((7, "Sữa", 0.8), (source["product_id"], source["product_name"], source["score"]))
        self.assertIn("32000", source["snippet"])

    def test_invalid_questions_and_limits_skip_retrieval(self):
        for question, limit in [("", 1), ("  ", 3), ("x" * 4001, 1), ("Sữa", 0), ("Sữa", 11)]:
            self.assertEqual(422, self.ask(question, limit).status_code)
        self.catalog.query.assert_not_called()
        self.gemini.assert_not_called()

    def test_empty_retrieval_never_invents_an_answer(self):
        self.catalog.query.return_value = {"documents": [[]]}
        self.assertEqual([], self.ask().json()["sources"])
        self.gemini.assert_not_called()

    def test_sdk_details_are_not_returned(self):
        self.generate.side_effect = RuntimeError("private diagnostics")
        response = self.ask()
        self.assertEqual(502, response.status_code)
        self.assertNotIn("diagnostics", response.text)

    def test_blank_response_is_not_success(self):
        self.generate.return_value.text = " "
        self.assertEqual(502, self.ask().status_code)


if __name__ == "__main__":
    unittest.main()
