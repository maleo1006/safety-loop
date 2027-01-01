import asyncio
import sys

# Windows 下使用 SelectorEventLoop，兼容 psycopg 异步驱动
if sys.platform == "win32":
    asyncio.set_event_loop_policy(
        asyncio.WindowsSelectorEventLoopPolicy()
    )

from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.api.health import router as health_router
from app.api.qa import router as qa_router
from app.services.rag_service import RAGService

from fastapi.exceptions import RequestValidationError
from starlette.exceptions import HTTPException as StarletteHTTPException

from app.core.exception_handlers import (
    validation_exception_handler,
    http_exception_handler,
    unexpected_exception_handler,
)

from app.core.middleware import request_logging_middleware


@asynccontextmanager
async def lifespan(app: FastAPI):
    """管理 RAG 服务生命周期。"""
    rag_service = RAGService()
    await rag_service.initialize()
    app.state.rag_service = rag_service

    try:
        yield
    finally:
        await rag_service.close()


app = FastAPI(
    title="Safety-RAG",
    description="施工安全规范智能问答与隐患辅助分析服务",
    version="0.1.0",
    lifespan=lifespan,
)

app.middleware("http")(request_logging_middleware)

app.include_router(
    health_router,
    prefix="/api/v1",
)

app.include_router(
    qa_router,
    prefix="/api/v1",
)

app.add_exception_handler(
    RequestValidationError,
    validation_exception_handler,
)

app.add_exception_handler(
    StarletteHTTPException,
    http_exception_handler,
)

app.add_exception_handler(
    Exception,
    unexpected_exception_handler,
)

@app.get("/")
def root():
    return {
        "service": "safety-rag",
        "status": "running",
    }
