
from FlagEmbedding import FlagModel


def test_bge_small_model():
    print("\n========== 加载 BGE-small-zh-v1.5 ==========")

    model = FlagModel(
        "BAAI/bge-small-zh-v1.5",
        query_instruction_for_retrieval="为这个句子生成表示以用于检索相关文章：",
        use_fp16=False,
    )

    print("模型加载成功")

    sentences = [
        "施工现场必须建立安全生产责任制。",
        "工程项目部应制定安全教育培训制度。",
    ]

    embeddings = model.encode(
        sentences,
        batch_size=2,
        max_length=512,
    )

    print("向量形状：", embeddings.shape)
    print("向量维度：", embeddings.shape[1])
    print("第一个向量前5个值：", embeddings[0][:5])

    assert embeddings.shape == (2, 512)

    print("========== Embedding 测试通过 ==========")
