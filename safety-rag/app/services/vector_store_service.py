from langchain_postgres import PGVectorStore

from app.core.database import create_pg_engine, close_pg_engine
from app.services.embedding_service import EmbeddingService
from app.services.chunk_converter import ChunkConverter


class VectorStoreService:
    """PostgreSQL 向量存储服务。"""

    TABLE_NAME = "safety_chunks"
    SCHEMA_NAME = "public"
    VECTOR_DIMENSION = 512
    BATCH_SIZE = 16

    def __init__(self, embedding_service: EmbeddingService | None = None):
        self.embedding_service = embedding_service or EmbeddingService()
        self.engine = None
        self.vector_store = None

    async def initialize(self) -> None:
        """初始化 PGVectorStore，连接已经存在的向量表。"""

        if self.vector_store is not None:
            return

        self.engine = create_pg_engine()

        try:
            self.vector_store = PGVectorStore.create_sync(
                engine=self.engine,
                embedding_service=self.embedding_service,
                table_name=self.TABLE_NAME,
                schema_name=self.SCHEMA_NAME,
                content_column="content",
                embedding_column="embedding",
                id_column="langchain_id",
                metadata_json_column="langchain_metadata",
            )
        except Exception:
            await close_pg_engine(self.engine)
            self.engine = None
            raise

    async def add_chunks(
            self,
            chunks: list[dict],
            batch_size: int = BATCH_SIZE,
    ) -> int:
        """批量将 Chunk 转换为 Document 并写入向量数据库。"""

        if self.vector_store is None:
            raise RuntimeError("请先调用 initialize() 初始化向量存储")

        if not chunks:
            return 0

        if batch_size <= 0:
            raise ValueError("batch_size 必须大于 0")

        total = 0

        for start in range(0, len(chunks), batch_size):
            batch = chunks[start:start + batch_size]

            documents = ChunkConverter.chunks_to_documents(batch)
            ids = [
                document.metadata["chunk_id"]
                for document in documents
            ]

            self.vector_store.add_documents(
                documents=documents,
                ids=ids,
            )

            total += len(documents)

        return total

    async def close(self) -> None:
        """关闭向量数据库连接。"""

        if self.engine is not None:
            await close_pg_engine(self.engine)
            self.engine = None
            self.vector_store = None