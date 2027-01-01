
from langchain_openai import ChatOpenAI

from app.core.config import get_settings


class LLMService:
    """大语言模型服务。"""

    def __init__(self):
        self.settings = get_settings()
        self.llm = self._create_llm()

    def _create_llm(self) -> ChatOpenAI:
        """初始化 OpenAI 兼容接口模型。"""
        if not self.settings.llm_base_url:
            raise ValueError("未配置 LLM_BASE_URL")

        if not self.settings.llm_api_key:
            raise ValueError("未配置 LLM_API_KEY")

        if not self.settings.llm_model:
            raise ValueError("未配置 LLM_MODEL")

        return ChatOpenAI(
            base_url=self.settings.llm_base_url,
            api_key=self.settings.llm_api_key,
            model=self.settings.llm_model,
            temperature=self.settings.llm_temperature,
            timeout=self.settings.llm_timeout_seconds,
            max_retries=2,
        )

    def get_llm(self) -> ChatOpenAI:
        """获取模型实例。"""
        return self.llm
