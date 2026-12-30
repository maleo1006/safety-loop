from fastapi import FastAPI

from app.api.health import router as health_router

app = FastAPI(
    title="Safety-RAG",
    description="施工安全规范智能问答与隐患辅助分析服务",
    version="0.1.0",
)

app.include_router(
    health_router,
    prefix="/api/v1",
)


@app.get("/")
def root():
    return {
        "service": "safety-rag",
        "status": "running",
    }