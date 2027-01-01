import numpy as np
import pytest

import app.services.embedding_service as embedding_module
from app.services.embedding_service import EmbeddingService


@pytest.fixture
def fake_model_factory(monkeypatch):
    """替换真实 FlagModel，避免测试时加载真实模型。"""

    instances = []

    class FakeFlagModel:
        def __init__(self, model_name, **kwargs):
            self.model_name = model_name
            self.init_kwargs = kwargs
            self.encode_calls = []
            self.encode_queries_calls = []

            instances.append(self)

        def encode(self, texts, **kwargs):
            self.encode_calls.append((texts, kwargs))

            # 模拟返回 N 条 512 维、已归一化的向量
            vectors = np.zeros(
                (len(texts), 512),
                dtype=np.float32,
            )
            vectors[:, 0] = 1.0

            return vectors

        def encode_queries(self, texts, **kwargs):
            self.encode_queries_calls.append((texts, kwargs))

            # 模拟返回 N 条 512 维、已归一化的向量
            vectors = np.zeros(
                (len(texts), 512),
                dtype=np.float32,
            )
            vectors[:, 0] = 1.0

            return vectors

    def factory(model_name, **kwargs):
        return FakeFlagModel(model_name, **kwargs)

    monkeypatch.setattr(
        embedding_module,
        "FlagModel",
        factory,
    )

    return instances


def test_embed_documents_returns_correct_shape(fake_model_factory):
    """测试批量文档向量的维度和数据类型。"""

    service = EmbeddingService()

    vectors = service.encode_documents(
        ["施工现场安全管理", "建筑施工安全检查标准"]
    )

    assert vectors.shape == (2, 512)
    assert vectors.dtype == np.float32

    # 检查向量归一化
    norms = np.linalg.norm(vectors, axis=1)
    assert np.allclose(norms, 1.0)


def test_embed_query_returns_correct_shape(fake_model_factory):
    """测试查询向量的维度和数据类型。"""

    service = EmbeddingService()

    vector = service.encode_query("施工现场有哪些安全检查项目？")

    assert vector.shape == (512,)
    assert vector.dtype == np.float32

    assert np.isclose(np.linalg.norm(vector), 1.0)


def test_model_is_loaded_only_once(fake_model_factory):
    """测试模型懒加载，并且多次调用只加载一次。"""

    service = EmbeddingService()

    # 初始化服务时不加载模型
    assert len(fake_model_factory) == 0

    service.embed_documents(["测试文档"])
    assert len(fake_model_factory) == 1

    service.embed_query("测试问题")
    assert len(fake_model_factory) == 1

    # 两次调用复用同一个模型实例
    model = fake_model_factory[0]

    assert len(model.encode_calls) == 1
    assert len(model.encode_queries_calls) == 1


def test_model_initialization_parameters(fake_model_factory):
    """测试模型初始化配置。"""

    service = EmbeddingService()

    service.embed_query("测试问题")

    model = fake_model_factory[0]

    assert model.model_name == "BAAI/bge-small-zh-v1.5"
    assert model.init_kwargs["use_fp16"] is False
    assert model.init_kwargs["normalize_embeddings"] is True


def test_embedding_call_parameters(fake_model_factory):
    """测试文档和查询编码参数。"""

    service = EmbeddingService()

    service.embed_documents(["测试文档"])
    service.embed_query("测试问题")

    model = fake_model_factory[0]

    _, document_kwargs = model.encode_calls[0]
    _, query_kwargs = model.encode_queries_calls[0]

    assert document_kwargs["batch_size"] == 8
    assert document_kwargs["max_length"] == 512
    assert document_kwargs["convert_to_numpy"] is True

    assert query_kwargs["batch_size"] == 8
    assert query_kwargs["max_length"] == 512
    assert query_kwargs["convert_to_numpy"] is True


@pytest.mark.parametrize(
    "texts, expected_exception",
    [
        ("单个字符串", TypeError),
        ([], ValueError),
        ([""], ValueError),
        (["   "], ValueError),
        ([123], TypeError),
    ],
)
def test_invalid_document_inputs(
        fake_model_factory,
        texts,
        expected_exception,
):
    """测试非法文档输入。"""

    service = EmbeddingService()

    with pytest.raises(expected_exception):
        service.embed_documents(texts)

    # 非法输入不应该触发模型加载
    assert len(fake_model_factory) == 0


@pytest.mark.parametrize(
    "query, expected_exception",
    [
        ("", ValueError),
        ("   ", ValueError),
        (123, TypeError),
    ],
)
def test_invalid_query_inputs(
        fake_model_factory,
        query,
        expected_exception,
):
    """测试非法查询输入。"""

    service = EmbeddingService()

    with pytest.raises(expected_exception):
        service.embed_query(query)

    assert len(fake_model_factory) == 0