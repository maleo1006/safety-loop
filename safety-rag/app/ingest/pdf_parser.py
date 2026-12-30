
from pathlib import Path

import pymupdf


def parse_pdf(pdf_path: str) -> list[dict]:
    """
    解析 PDF，保留 PDF 页码和标准印刷页码。
    """
    path = Path(pdf_path)

    if not path.exists():
        raise FileNotFoundError(f"PDF 文件不存在：{path}")

    pages = []

    with pymupdf.open(path) as pdf:
        for page_index, page in enumerate(pdf):
            pdf_page = page_index + 1
            text = page.get_text("text").strip()

            # 本标准从 PDF 第 3 页开始，印刷页码为 1
            printed_page = pdf_page - 2 if pdf_page >= 3 else None

            pages.append({
                "pdf_page": pdf_page,
                "printed_page": printed_page,
                "text": text
            })

    return pages
