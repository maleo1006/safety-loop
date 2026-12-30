
from app.ingest.pdf_parser import parse_pdf


def test_parse_pdf():
    pdf_path = "data/raw/JGJ_59.pdf"
    pages = parse_pdf(pdf_path)

    assert len(pages) == 56

    # 检查正文、评分方法和附录
    target_pages = [7, 9, 35, 36, 37, 38, 56]

    for page_num in target_pages:
        page = pages[page_num - 1]

        print(f"\n========== PDF 第 {page_num} 页 ==========")
        print(
            f"PDF 第 {page['pdf_page']} 页，"
            f"标准第 {page['printed_page']} 页"
        )

        assert page["pdf_page"] == page_num


