import asyncio
import sys

from app.services.vector_store_service import VectorStoreService


async def main():
    service = VectorStoreService()

    try:
        await service.initialize()

        query = "施工现场安全生产检查应当检查哪些内容？"

        print(f"检索问题：{query}")
        print("\n开始检索...\n")

        results = service.vector_store.similarity_search_with_score(
            query,
            k=5,
        )

        for index, (document, score) in enumerate(results, start=1):
            print(f"========== Top {index} ==========")
            print(f"相似度分数：{score}")
            print(f"内容：{document.page_content}")
            print(f"条款编号：{document.metadata.get('clause_no')}")
            print(f"章节：{document.metadata.get('chapter')}")
            print(f"页码：{document.metadata.get('printed_page_start')}")
            print()

    finally:
        await service.close()


if __name__ == "__main__":
    if sys.platform == "win32":
        asyncio.set_event_loop_policy(
            asyncio.WindowsSelectorEventLoopPolicy()
        )

    asyncio.run(main())