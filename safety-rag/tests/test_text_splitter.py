
from app.ingest.text_splitter import split_long_chunks


def test_short_chunk_should_not_be_split():
    """短文本应该保持原样，元数据不能丢失。"""
    chunks = [
        {
            "chunk_id": "test-001",
            "clause_no": "3.1.1",
            "pdf_page_start": 10,
            "pdf_page_end": 10,
            "content": "安全管理检查评定应符合相关规定。",
        }
    ]

    result = split_long_chunks(chunks)

    assert len(result) == 1
    assert result[0]["content"] == chunks[0]["content"]
    assert result[0]["clause_no"] == "3.1.1"
    assert result[0]["pdf_page_start"] == 10


def test_long_chunk_should_be_split_and_keep_metadata():
    """长文本应该被拆分，每个子 Chunk 都继承原始元数据。"""
    chunks = [
        {
            "chunk_id": "test-002",
            "clause_no": "3.1.2",
            "item_no": "1",
            "item_name": "安全生产责任制",
            "pdf_page_start": 10,
            "pdf_page_end": 12,
            "printed_page_start": 8,
            "printed_page_end": 10,
            "content": "安全生产管理要求。" * 150,
        }
    ]

    result = split_long_chunks(
        chunks,
        chunk_size=500,
        chunk_overlap=100,
    )

    assert len(result) > 1

    for index, chunk in enumerate(result):
        assert len(chunk["content"]) <= 500
        assert chunk["clause_no"] == "3.1.2"
        assert chunk["item_no"] == "1"
        assert chunk["item_name"] == "安全生产责任制"
        assert chunk["pdf_page_start"] == 10
        assert chunk["pdf_page_end"] == 12
        assert chunk["printed_page_start"] == 8
        assert chunk["printed_page_end"] == 10
        assert chunk["parent_chunk_id"] == "test-002"
        assert chunk["split_index"] == index
