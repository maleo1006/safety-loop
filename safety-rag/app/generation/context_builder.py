
from langchain_core.documents import Document


class ContextBuilder:
    """将检索结果整理为 LLM 可使用的上下文。"""

    @staticmethod
    def build_context(documents: list[Document]) -> str:
        """将检索到的文档及其元数据拼接为上下文。"""
        if not documents:
            return "没有检索到相关规范资料。"

        context_parts = []

        for index, document in enumerate(documents, start=1):
            metadata = document.metadata

            chunk_id = metadata.get("chunk_id", "")
            clause_no = metadata.get("clause_no") or "未标注"
            document_name = metadata.get("document_name", "未知文档")
            standard_code = metadata.get("standard_code", "未知标准")
            printed_page = metadata.get("printed_page_start", "未知")

            context_part = (
                f"[参考资料 {index}]\n"
                f"chunk_id: {chunk_id}\n"
                f"规范名称: {document_name}\n"
                f"标准编号: {standard_code}\n"
                f"条款编号: {clause_no}\n"
                f"页码: {printed_page}\n"
                f"原文内容:\n{document.page_content}\n"
            )

            context_parts.append(context_part)

        return "\n".join(context_parts)
