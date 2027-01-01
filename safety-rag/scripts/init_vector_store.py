import asyncio
import sys

from app.core.database import create_pg_engine, close_pg_engine


async def main():
    engine = create_pg_engine()

    try:
        engine.init_vectorstore_table(
            table_name="safety_chunks",
            vector_size=512,
            schema_name="public",
            content_column="content",
            embedding_column="embedding",
            metadata_json_column="langchain_metadata",
            id_column="langchain_id",
            store_metadata=True,
            overwrite_existing=False,
        )

        print("向量表 safety_chunks 创建成功！")

    finally:
        await close_pg_engine(engine)
        print("数据库连接已关闭")


if __name__ == "__main__":
    # Windows 下使用 psycopg3 兼容的事件循环
    if sys.platform == "win32":
        asyncio.set_event_loop_policy(
            asyncio.WindowsSelectorEventLoopPolicy()
        )

    asyncio.run(main())