
from pydantic import BaseModel, Field


class Citation(BaseModel):
    """回答引用的规范依据。"""

    chunk_id: str = Field(
        description="引用内容对应的原始 Chunk ID"
    )
    clause_no: str | None = Field(
        default=None,
        description="规范条款编号"
    )
    quote: str = Field(
        description="引用的原文内容"
    )


class RAGAnswer(BaseModel):
    """Safety-RAG 结构化回答。"""

    answer: str = Field(
        description="针对用户问题的直接回答"
    )

    risk_observations: list[str] = Field(
        default_factory=list,
        description="识别出的安全风险或隐患"
    )

    rectification_suggestions: list[str] = Field(
        default_factory=list,
        description="针对风险提出的整改建议"
    )

    citations: list[Citation] = Field(
        default_factory=list,
        description="回答引用的规范依据"
    )

    insufficient_evidence: bool = Field(
        default=False,
        description="现有检索资料是否不足以支持回答"
    )
