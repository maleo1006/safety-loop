from langchain_postgres import PGEngine

from app.core.config import get_settings

def create_pg_engine() -> PGEngine:
    """创建 PostgreSQL 向量数据库引擎。"""
    settings = get_settings()

    return PGEngine.from_connection_string(
        url=settings.rag_database_url,
    )


async def close_pg_engine(engine: PGEngine) -> None:
    """关闭 PostgreSQL 连接池。"""
    await engine.close()