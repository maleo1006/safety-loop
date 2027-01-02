
import re

from langchain_core.documents import Document

from app.schemas.answer import RAGAnswer, Citation


class CitationValidator:
    """验证回答结论及其引用证据。"""

    @staticmethod
    def _normalize_text(text: str) -> str:
        """统一空白字符，处理 PDF 换行造成的匹配问题。"""
        return re.sub(r"\s+", "", text)

    @staticmethod
    def validate(
            answer: RAGAnswer,
            documents: list[Document],
    ) -> RAGAnswer:
        """验证结论证据，生成可信引用。"""

        allowed_chunks = {
            document.metadata.get("chunk_id"): document
            for document in documents
            if document.metadata.get("chunk_id")
        }

        valid_claims = []
        invalid_claims = []

        # 每个 Chunk 只保留一条引用
        citations_by_chunk = {}

        for evidence in answer.claim_evidence:
            document = allowed_chunks.get(evidence.chunk_id)

            # 必须属于本次检索结果
            if document is None:
                invalid_claims.append(evidence.claim)
                continue

            quote = evidence.quote.strip()
            content = document.page_content

            # 引用原文必须真实存在，忽略空白字符差异
            normalized_quote = CitationValidator._normalize_text(quote)
            normalized_content = CitationValidator._normalize_text(content)

            if not normalized_quote or normalized_quote not in normalized_content:
                invalid_claims.append(evidence.claim)
                continue

            # 结论不能为空
            if not evidence.claim.strip():
                invalid_claims.append(evidence.claim)
                continue

            metadata = document.metadata
            clause_no = metadata.get("clause_no")

            valid_claims.append(evidence.claim)

            existing = citations_by_chunk.get(evidence.chunk_id)

            if existing is None or len(normalized_quote) > len(
                    CitationValidator._normalize_text(existing.quote)
            ):
                citations_by_chunk[evidence.chunk_id] = Citation(
                    chunk_id=evidence.chunk_id,
                    clause_no=clause_no,
                    quote=quote,
                )

        valid_citations = list(citations_by_chunk.values())

        answer.citations = valid_citations

        # 有关键结论缺少有效证据，或没有任何有效证据
        if invalid_claims or not valid_claims:
            answer.insufficient_evidence = True

        # 引用不足时不把未经支持的回答当作可靠结论
        if answer.insufficient_evidence:
            answer.answer = (
                "当前检索到的规范资料不足以支持完整、可靠的回答。"
                "建议补充相关规范资料或调整问题后重新检索。"
            )
            answer.risk_observations = []
            answer.rectification_suggestions = []

        return answer
