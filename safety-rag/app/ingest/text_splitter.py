
from langchain_text_splitters import RecursiveCharacterTextSplitter


def split_long_chunks(
        chunks: list[dict],
        chunk_size: int = 500,
        chunk_overlap: int = 100,
) -> list[dict]:
    """
    使用 LangChain 对过长的结构化 Chunk 进行二次切分。

    短 Chunk 保持原样；
    长 Chunk 拆分后，子 Chunk 继承原始元数据。
    """

    splitter = RecursiveCharacterTextSplitter(
        chunk_size=chunk_size,
        chunk_overlap=chunk_overlap,
        separators=["\n\n", "\n", "。", "；", "，", " ", ""],
        length_function=len,
    )

    result = []

    for chunk in chunks:
        content = chunk["content"]

        # 短文本不拆分
        if len(content) <= chunk_size:
            result.append(chunk.copy())
            continue

        # 只拆分文本内容
        text_parts = splitter.split_text(content)

        for index, text_part in enumerate(text_parts):
            new_chunk = chunk.copy()

            new_chunk["content"] = text_part
            new_chunk["parent_chunk_id"] = chunk.get("chunk_id")
            new_chunk["split_index"] = index

            result.append(new_chunk)

    return result
