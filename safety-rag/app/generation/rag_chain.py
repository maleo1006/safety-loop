
from langchain_core.runnables import Runnable
from langchain_core.documents import Document

from app.schemas.answer import RAGAnswer
from app.services.llm_service import LLMService
from app.generation.prompt import create_rag_prompt
from app.generation.context_builder import ContextBuilder
from app.generation.citation_validator import CitationValidator


class RAGChain:
    """RAG 问答生成链。"""

    def __init__(self, llm_service: LLMService | None = None):
        self.llm_service = llm_service or LLMService()

        llm = self.llm_service.get_llm()
        structured_llm = llm.with_structured_output(RAGAnswer)

        self.prompt = create_rag_prompt()
        self.chain: Runnable = self.prompt | structured_llm

    def generate(
            self,
            question: str,
            documents: list[Document],
    ) -> RAGAnswer:
        """根据问题和检索结果生成经过引用验证的回答。"""

        if not question or not question.strip():
            raise ValueError("用户问题不能为空")

        # 没有检索结果时，不调用大模型
        if not documents:
            return RAGAnswer(
                answer="当前知识库中没有检索到相关规范资料，暂时无法回答该问题。",
                insufficient_evidence=True,
            )

        # 组装上下文
        context = ContextBuilder.build_context(documents)

        # 调用大模型生成回答
        result = self.chain.invoke(
            {
                "question": question.strip(),
                "context": context,
            }
        )

        # 验证引用
        result = CitationValidator.validate(result, documents)

        # 引用全部无效时，避免将缺乏依据的内容作为可靠结论返回
        if result.insufficient_evidence:
            result.answer = (
                "当前检索到的规范资料不足以支持可靠回答。"
                "建议补充相关规范资料或调整问题后重新检索。"
            )
            result.risk_observations = []
            result.rectification_suggestions = []

        return result
