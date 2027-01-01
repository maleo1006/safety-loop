from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Safety-RAG 应用配置。"""

    app_env: str = "local"
    app_host: str = "0.0.0.0"
    app_port: int = 8001

    rag_database_url: str

    # 内部服务鉴权
    internal_api_key: str

    # LLM 配置
    llm_base_url: str | None = None
    llm_api_key: str | None = None
    llm_model: str | None = None

    # 生成参数
    llm_temperature: float = 0.1
    llm_timeout_seconds: int = 60

    # HTTP 请求参数
    request_timeout_seconds: int = 90
    max_question_length: int = 1000

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )


@lru_cache
def get_settings() -> Settings:
    """获取缓存的应用配置。"""
    return Settings()