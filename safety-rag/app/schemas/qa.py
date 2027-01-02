from pydantic import BaseModel, Field, field_validator

from app.core.config import get_settings


settings = get_settings()


class AskRequest(BaseModel):
    """规范问答请求。"""

    request_id: str | None = Field(
        default=None,
        min_length=1,
        max_length=64,
    )

    question: str = Field(
        min_length=1,
        max_length=settings.max_question_length,
    )

    top_k: int = Field(
        default=5,
        ge=1,
        le=20,
    )

    @field_validator("request_id", "question")
    @classmethod
    def strip_string(cls, value: str | None):
        if value is None:
            return value

        value = value.strip()

        if not value:
            raise ValueError("字段不能为空")

        return value


class CitationResponse(BaseModel):
    """规范引用响应。"""

    chunk_id: str
    doc_code: str | None = None
    doc_name: str | None = None
    version: str | None = None
    clause_no: str | None = None
    page_start: int | None = None
    page_end: int | None = None
    quote: str


class RetrievalInfo(BaseModel):
    """检索过程信息。"""

    strategy: str = "vector"
    candidate_count: int = 0
    returned_count: int = 0


class AskResponse(BaseModel):
    """规范问答响应。"""

    request_id: str
    answer: str
    citations: list[CitationResponse] = Field(
        default_factory=list
    )
    insufficient_evidence: bool = False
    retrieval: RetrievalInfo
