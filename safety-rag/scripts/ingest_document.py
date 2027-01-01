import argparse
import asyncio
import sys
from pathlib import Path

from app.ingest.pdf_parser import parse_pdf
from app.ingest.chunker import chunk_pages
from app.services.vector_store_service import VectorStoreService


async def main(pdf_path: str):
    """执行 PDF 解析、Chunk 切分和向量入库。"""

    print("开始解析 PDF...")
    pages = parse_pdf(pdf_path)
    print(f"PDF 解析完成，共 {len(pages)} 页")

    print("开始切分 Chunk...")
    chunks = chunk_pages(pages)
    print(f"Chunk 切分完成，共 {len(chunks)} 个")

    if not chunks:
        print("没有生成 Chunk，终止入库")
        return

    service = VectorStoreService()

    try:
        print("正在初始化向量数据库...")
        await service.initialize()

        print("开始批量向量入库...")
        total = await service.add_chunks(chunks)

        print("\n========== 入库完成 ==========")
        print(f"PDF 页面数：{len(pages)}")
        print(f"Chunk 总数：{len(chunks)}")
        print(f"处理成功数：{total}")
        print("向量数据表：safety_chunks")

    finally:
        await service.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        description="Safety-RAG PDF 文档向量入库"
    )
    parser.add_argument(
        "pdf_path",
        help="待导入的 PDF 文件路径",
    )

    args = parser.parse_args()

    if sys.platform == "win32":
        asyncio.set_event_loop_policy(
            asyncio.WindowsSelectorEventLoopPolicy()
        )

    asyncio.run(main(args.pdf_path))