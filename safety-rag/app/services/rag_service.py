
from langchain_core.documents import Document

from app.schemas.answer import RAGAnswer
from app.services.vector_store_service import VectorStoreService
from app.generation.rag_chain import RAGChain
from starlette.concurrency import run_in_threadpool


class RAGService:
    """RAG 问答业务服务。"""

    DEFAULT_TOP_K = 5

    def __init__(self):
        self.vector_store_service = VectorStoreService()
        self.rag_chain: RAGChain | None = None
        self.initialized = False

    async def initialize(self) -> None:
        """初始化 RAG 服务及向量存储。"""
        if self.initialized:
            return

        try:
            await self.vector_store_service.initialize()
            self.initialized = True
        except Exception:
            await self.vector_store_service.close()
            raise

    def _ask_with_details_sync(
            self,
            question: str,
            top_k: int,
    ) -> tuple[RAGAnswer, list[Document], int]:
        # 将原 ask_with_details 中的检索、
        # Document 提取、RAGChain 生成逻辑
        # 原样移到这里。
        if not self.initialized:
            raise RuntimeError("请先初始化 RAGService")

        if not question or not question.strip():
            raise ValueError("用户问题不能为空")

        if not 1 <= top_k <= 20:
            raise ValueError("top_k 必须在 1 到 20 之间")

            # 1. 向量检索
        search_results = (
            self.vector_store_service.vector_store
            .similarity_search_with_score(
                question.strip(),
                k=top_k,
            )
        )

        # 2. 保留真实检索文档
        documents = [
            document for document, score in search_results
        ]

        candidate_count = len(search_results)

        # 3. 无检索结果时直接返回
        if not documents:
            answer = RAGAnswer(
                answer="当前知识库中没有检索到相关规范资料，暂时无法回答该问题。",
                insufficient_evidence=True,
            )
            return answer, documents, candidate_count

        # 4. 延迟初始化生成链
        if self.rag_chain is None:
            self.rag_chain = RAGChain()

        # 5. 生成答案并验证引用
        answer = self.rag_chain.generate(
            question=question.strip(),
            documents=documents,
        )

        return answer, documents, candidate_count

    async def ask_with_details(
            self,
            question: str,
            top_k: int = DEFAULT_TOP_K,
    ) -> tuple[RAGAnswer, list[Document], int]:

        if not self.initialized:
            raise RuntimeError("请先初始化 RAGService")

        if not question or not question.strip():
            raise ValueError("用户问题不能为空")

        if not 1 <= top_k <= 20:
            raise ValueError("top_k 必须在 1 到 20 之间")

        return await run_in_threadpool(
            self._ask_with_details_sync,
            question.strip(),
            top_k,
        )

    async def ask(
            self,
            question: str,
            top_k: int = DEFAULT_TOP_K,
    ) -> RAGAnswer:
        """只返回问答结果的简化接口。"""
        answer, _, _ = await self.ask_with_details(
            question=question,
            top_k=top_k,
        )
        return answer

    async def close(self) -> None:
        """释放 RAG 服务资源。"""
        try:
            await self.vector_store_service.close()
        finally:
            self.rag_chain = None
            self.initialized = False
