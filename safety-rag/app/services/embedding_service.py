
from typing import Sequence

import numpy as np
from FlagEmbedding import FlagModel
from langchain_core.embeddings import Embeddings


class EmbeddingService(Embeddings):
    """
    BGE Embedding 服务。

    同时兼容 LangChain Embeddings 接口：
    - embed_documents：批量生成文档向量
    - embed_query：生成查询向量
    """

    MODEL_NAME = "BAAI/bge-small-zh-v1.5"
    EMBEDDING_DIMENSION = 512

    BATCH_SIZE = 8
    MAX_LENGTH = 512

    QUERY_INSTRUCTION = "为这个句子生成表示以用于检索相关文章："

    def __init__(self):
        self._model = None

    def _load_model(self) -> FlagModel:
        """
        懒加载模型。

        只有第一次真正需要生成向量时才加载，
        后续调用复用同一个模型实例。
        """
        if self._model is None:
            self._model = FlagModel(
                self.MODEL_NAME,
                query_instruction_for_retrieval=self.QUERY_INSTRUCTION,
                use_fp16=False,
                normalize_embeddings=True,
            )

        return self._model

    @staticmethod
    def _validate_texts(texts: Sequence[str]) -> None:
        if isinstance(texts, str):
            raise TypeError("texts 必须是字符串列表，不能直接传入单个字符串")

        if not texts:
            raise ValueError("texts 不能为空")

        for index, text in enumerate(texts):
            if not isinstance(text, str):
                raise TypeError(f"texts[{index}] 必须是字符串")

            if not text.strip():
                raise ValueError(f"texts[{index}] 不能为空字符串")

    def embed_documents(
            self,
            texts: list[str],
    ) -> list[list[float]]:
        """
        批量生成文档向量，兼容 LangChain。
        """
        self._validate_texts(texts)

        model = self._load_model()

        embeddings = model.encode(
            list(texts),
            batch_size=self.BATCH_SIZE,
            max_length=self.MAX_LENGTH,
            convert_to_numpy=True,
        )

        embeddings = np.asarray(embeddings, dtype=np.float32)

        expected_shape = (len(texts), self.EMBEDDING_DIMENSION)

        if embeddings.shape != expected_shape:
            raise ValueError(
                f"文档向量维度异常：期望 {expected_shape}，"
                f"实际 {embeddings.shape}"
            )

        return embeddings.tolist()

    def embed_query(self, text: str) -> list[float]:
        """
        生成单条查询向量，兼容 LangChain。
        """
        if not isinstance(text, str):
            raise TypeError("query 必须是字符串")

        if not text.strip():
            raise ValueError("query 不能为空字符串")

        model = self._load_model()

        embeddings = model.encode_queries(
            [text],
            batch_size=self.BATCH_SIZE,
            max_length=self.MAX_LENGTH,
            convert_to_numpy=True,
        )

        embeddings = np.asarray(embeddings, dtype=np.float32)

        expected_shape = (1, self.EMBEDDING_DIMENSION)

        if embeddings.shape != expected_shape:
            raise ValueError(
                f"查询向量维度异常：期望 {expected_shape}，"
                f"实际 {embeddings.shape}"
            )

        return embeddings[0].tolist()

    # 提供更直观的业务方法名

    def encode_documents(
            self,
            texts: list[str],
    ) -> np.ndarray:
        return np.asarray(
            self.embed_documents(texts),
            dtype=np.float32,
        )

    def encode_query(self, text: str) -> np.ndarray:
        return np.asarray(
            self.embed_query(text),
            dtype=np.float32,
        )
