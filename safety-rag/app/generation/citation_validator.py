
from langchain_core.documents import Document

from app.schemas.answer import RAGAnswer, Citation


class CitationValidator:
    """验证模型生成的引用是否来自本次检索结果。"""

    @staticmethod
    def validate(
            answer: RAGAnswer,
            documents: list[Document],
    ) -> RAGAnswer:
        """过滤不存在或不符合检索结果的引用。"""

        # 建立本次检索结果的引用白名单
        allowed_chunks = {
            document.metadata.get("chunk_id"): document
            for document in documents
            if document.metadata.get("chunk_id")
        }

        valid_citations = []

        for citation in answer.citations:
            document = allowed_chunks.get(citation.chunk_id)

            # 不属于本次检索结果，直接丢弃
            if document is None:
                continue

            metadata = document.metadata

            # 条款编号以真实检索结果为准
            actual_clause_no = metadata.get("clause_no")

            # 引用原文必须来自对应 Chunk
            if citation.quote.strip() not in document.page_content:
                continue

            valid_citations.append(
                Citation(
                    chunk_id=citation.chunk_id,
                    clause_no=actual_clause_no,
                    quote=citation.quote,
                )
            )

        answer.citations = valid_citations

        # 如果原本有引用，但全部未通过验证，则标记证据不足
        if not valid_citations:
            answer.insufficient_evidence = True

        return answer
