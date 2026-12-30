
from app.ingest.pdf_parser import parse_pdf
from app.ingest.chunker import chunk_pages, _merge_wrapped_lines
from app.ingest.text_splitter import split_long_chunks

def test_chunk_pages():
    from collections import Counter
    pages = parse_pdf("data/raw/JGJ_59.pdf")
    chunks = chunk_pages(pages)

    assert len(chunks) > 0

    # 检查普通条款
    clause_311 = [
        c for c in chunks
        if c["clause_no"] == "3.1.1"
    ]
    assert len(clause_311) == 1
    assert clause_311[0]["content_type"] == "clause"

    # 检查检查项目
    safety_item = [
        c for c in chunks
        if c["clause_no"] == "3.1.3"
           and c["item_name"] == "安全生产责任制"
    ]
    assert len(safety_item) == 1

    assert "责任制" in safety_item[0]["content"]

    # 检查跨页检查项目
    inspection_item = [
        c for c in chunks
        if c["clause_no"] == "3.1.3"
           and c["item_name"] == "安全检查"
    ]
    assert len(inspection_item) == 1

    # 安全检查从 PDF 第9页延续到第10页
    assert inspection_item[0]["pdf_page_start"] == 9
    assert inspection_item[0]["pdf_page_end"] == 10

    # 检查下一条款是否正确识别
    clause_314 = [
        c for c in chunks
        if c["clause_no"] == "3.1.4"
    ]
    assert len(clause_314) > 0

    print(f"\n总 Chunk 数量：{len(chunks)}")

    print("\n========== 3.1.3 检查结果 ==========")

    print("\n========== 各条款 Chunk 数量 ==========")

    clause_counts = Counter(
        chunk["clause_no"] for chunk in chunks
    )

    for clause_no, count in sorted(clause_counts.items()):
        print(f"{clause_no}: {count}")

    print("\n========== Chunk 页码完整性检查 ==========")

    missing_pages = []

    for chunk in chunks:
        if (
                chunk.get("pdf_page_start") is None
                or chunk.get("pdf_page_end") is None
        ):
            missing_pages.append(chunk)

    print(f"总 Chunk 数量：{len(chunks)}")
    print(f"缺少页码的 Chunk 数量：{len(missing_pages)}")

    for chunk in missing_pages[:10]:
        print(
            chunk.get("clause_no"),
            chunk.get("item_name"),
            chunk.get("content", "")[:100]
        )

    print("\n========== 5.0.3 异常排查 ==========")

    for chunk in chunks:
        if chunk["clause_no"] == "5.0.3":
            print(
                f"\n类型：{chunk['content_type']}"
                f"\n检查项目：{chunk['item_name']}"
                f"\nPDF 页码：{chunk['pdf_page_start']}"
                f" - {chunk['pdf_page_end']}"
            )
            print(chunk["content"][:200])
            print("-" * 60)

    for chunk in chunks:
        if chunk["clause_no"] == "3.1.3":
            print(
                f"\n检查项目：{chunk['item_name']}"
                f"\nPDF 页码：{chunk['pdf_page_start']}"
                f" - {chunk['pdf_page_end']}"
                f"\n标准页码：{chunk['printed_page_start']}"
                f" - {chunk['printed_page_end']}"
            )
            print(chunk["content"][:400])

    # 检查跨页时没有把印刷页码混入正文
    assert "\n8\n" not in inspection_item[0]["content"]
    assert not inspection_item[0]["content"].endswith("\n8")

    print("\n========== 测试通过 ==========")

def test_merge_wrapped_lines_merges_chinese_words():
    """普通正文中被 PDF 换行拆开的中文词语应该合并。"""
    lines = [
        "安全生产责任",
        "制；",
    ]

    result = _merge_wrapped_lines(lines)

    assert result == ["安全生产责任制；"]


def test_merge_wrapped_lines_preserves_structure():
    """条款号、检查项目和子项编号不能被合并。"""
    lines = [
        "3.1.3 安全管理",
        "1 安全生产责任制",
        "安全生产责任",
        "制；",
        "2 安全检查",
        "1）建立安全检查制度",
        "2）定期开展安全检查",
    ]

    result = _merge_wrapped_lines(lines)

    assert result == [
        "3.1.3 安全管理",
        "1 安全生产责任制",
        "安全生产责任制；",
        "2 安全检查",
        "1）建立安全检查制度",
        "2）定期开展安全检查",
    ]


def test_merge_wrapped_lines_does_not_merge_across_page_number():
    """纯数字页码不能导致前后两行正文被错误拼接。"""
    lines = [
        "安全生产责任",
        "8",
        "制度建设",
    ]

    result = _merge_wrapped_lines(lines)

    assert result == [
        "安全生产责任",
        "8",
        "制度建设",
    ]


def test_merge_wrapped_lines_merges_subitem_content():
    """子项编号保留，子项正文的物理断行应该合并。"""
    lines = [
        "8）工程项目部应制定以伤亡事故控制、现场安全达标、文明施工为主要内容的安全",
        "生产管理目标；",
        "9）按安全生产管理目标和项目管理人员的安全生产责任制，应进行安全生产责任目",
        "标分解；",
        "10）应建立对安全生产责任制和责任目标的考核制度；",
    ]

    result = _merge_wrapped_lines(lines)

    assert result == [
        "8）工程项目部应制定以伤亡事故控制、现场安全达标、文明施工为主要内容的安全生产管理目标；",
        "9）按安全生产管理目标和项目管理人员的安全生产责任制，应进行安全生产责任目标分解；",
        "10）应建立对安全生产责任制和责任目标的考核制度；",
    ]


def test_real_pdf_langchain_split():
    """真实 PDF 的结构化 Chunk 经过 LangChain 二次切分后，元数据仍然完整。"""

    pages = parse_pdf("data/raw/JGJ_59.pdf")
    chunks = chunk_pages(pages)

    split_chunks = split_long_chunks(
        chunks,
        chunk_size=500,
        chunk_overlap=100,
    )

    assert len(split_chunks) >= len(chunks)

    for chunk in split_chunks:
        # 文本不能为空，且不能超过设定长度
        assert chunk["content"].strip()
        assert len(chunk["content"]) <= 500

        # 原始业务元数据必须保留
        assert chunk["clause_no"] is not None
        assert chunk["pdf_page_start"] is not None
        assert chunk["pdf_page_end"] is not None
        assert chunk["printed_page_start"] is not None
        assert chunk["printed_page_end"] is not None

    print(f"\n原始 Chunk 数量：{len(chunks)}")
    print(f"二次切分后数量：{len(split_chunks)}")
    print(
        "实际拆分增加数量：",
        len(split_chunks) - len(chunks)
    )

    print("\n========== LangChain 二次切分测试通过 ==========")

    print("\n========== 长度分布 ==========")

    lengths = [len(c["content"]) for c in split_chunks]

    print(f"最短长度：{min(lengths)}")
    print(f"最长长度：{max(lengths)}")
    print(f"平均长度：{sum(lengths) / len(lengths):.2f}")
    print(f"超过500字符：{sum(1 for n in lengths if n > 500)}")

    print("\n========== 短 Chunk 检查 ==========")

    short_chunks = [
        c for c in split_chunks
        if len(c["content"]) < 20
    ]

    print(f"小于20字符的 Chunk 数量：{len(short_chunks)}")

    for chunk in short_chunks:
        print("-" * 50)
        print("条款：", chunk["clause_no"])
        print("检查项目：", chunk["item_name"])
        print("内容：", repr(chunk["content"]))

    print("\n========== 异常短 Chunk 对应原文 ==========")

    for chunk in short_chunks:
        print(f"\n目标内容：{chunk['content']}")
        print(f"条款编号：{chunk['clause_no']}")
        print(f"PDF 页码：{chunk['pdf_page_start']}")

        page_no = chunk["pdf_page_start"]

        page = next(
            p for p in pages
            if p["pdf_page"] == page_no
        )

        print("该页原始文本：")
        print(page["text"][:1500])