import uuid

from langchain_core.documents import Document


class ChunkConverter:
    """将结构化 Chunk 转换为 LangChain Document。"""

    UUID_NAMESPACE = uuid.UUID("8b9c6a12-7f31-4d82-a6e5-2c9d8f0b1a43")

    @classmethod
    def generate_chunk_id(cls, chunk: dict) -> str:
        """根据 Chunk 内容生成确定性 UUID。"""

        identity = "|".join(
            str(chunk.get(key) or "")
            for key in (
                "standard_code",
                "clause_no",
                "item_no",
                "content_type",
                "content",
            )
        )

        return str(uuid.uuid5(cls.UUID_NAMESPACE, identity))

    @classmethod
    def chunk_to_document(cls, chunk: dict) -> Document:
        """将单个 Chunk 转换为 LangChain Document。"""

        content = chunk.get("content")
        if not isinstance(content, str) or not content.strip():
            raise ValueError("Chunk content 不能为空")

        metadata = {
            key: value
            for key, value in chunk.items()
            if key != "content"
        }

        metadata["chunk_id"] = cls.generate_chunk_id(chunk)

        return Document(
            page_content=content,
            metadata=metadata,
        )

    @classmethod
    def chunks_to_documents(cls, chunks: list[dict]) -> list[Document]:
        """批量转换 Chunk。"""

        return [cls.chunk_to_document(chunk) for chunk in chunks]