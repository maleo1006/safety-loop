import numpy as np

from app.services.embedding_service import EmbeddingService


def test_real_embedding_service():
    service = EmbeddingService()

    # 1. 测试文档向量
    documents = [
        "施工现场必须建立安全生产责任制度。",
        "建筑施工安全检查应按照相关标准执行。",
    ]

    document_vectors = service.encode_documents(documents)

    assert document_vectors.shape == (2, 512)
    assert document_vectors.dtype == np.float32

    # 2. 测试查询向量
    query_vector = service.encode_query(
        "施工现场安全生产有哪些要求？"
    )

    assert query_vector.shape == (512,)
    assert query_vector.dtype == np.float32

    # 3. 检查向量归一化
    document_norms = np.linalg.norm(
        document_vectors,
        axis=1,
    )

    query_norm = np.linalg.norm(query_vector)

    assert np.allclose(document_norms, 1.0, atol=1e-5)
    assert np.isclose(query_norm, 1.0, atol=1e-5)

    # 4. 检查文档与查询向量可以计算相似度
    similarities = document_vectors @ query_vector

    assert similarities.shape == (2,)
    assert np.all(np.isfinite(similarities))

    print("\n真实 BGE 模型测试通过")
    print("文档向量维度:", document_vectors.shape)
    print("查询向量维度:", query_vector.shape)
    print("文档向量范数:", document_norms)
    print("查询向量范数:", query_norm)
    print("余弦相似度:", similarities)


if __name__ == "__main__":
    test_real_embedding_service()