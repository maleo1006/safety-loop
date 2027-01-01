import asyncio
import sys

from app.services.vector_store_service import VectorStoreService


async def main():
    service = VectorStoreService()

    try:
        await service.initialize()

        print("PGVectorStore 初始化成功！")
        print("数据表：", service.TABLE_NAME)
        print("Schema：", service.SCHEMA_NAME)
        print("Embedding 维度：", service.VECTOR_DIMENSION)

    finally:
        await service.close()
        print("数据库连接已关闭")


if __name__ == "__main__":
    # Windows 下使用 psycopg3 兼容的事件循环
    if sys.platform == "win32":
        asyncio.set_event_loop_policy(
            asyncio.WindowsSelectorEventLoopPolicy()
        )

    asyncio.run(main())