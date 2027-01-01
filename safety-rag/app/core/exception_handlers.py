
import logging

from fastapi import Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException


logger = logging.getLogger(__name__)


async def validation_exception_handler(
        request: Request,
        exc: RequestValidationError,
) -> JSONResponse:
    """处理请求参数校验失败。"""
    request_id = getattr(request.state, "request_id", None)

    return JSONResponse(
        status_code=422,
        content={
            "request_id": request_id,
            "error": "VALIDATION_ERROR",
            "message": "请求参数不合法",
        },
    )


async def http_exception_handler(
        request: Request,
        exc: StarletteHTTPException,
) -> JSONResponse:
    """统一处理 HTTP 异常。"""
    request_id = getattr(request.state, "request_id", None)

    return JSONResponse(
        status_code=exc.status_code,
        content={
            "request_id": request_id,
            "error": "HTTP_ERROR",
            "message": str(exc.detail),
        },
        headers=exc.headers,
    )


async def unexpected_exception_handler(
        request: Request,
        exc: Exception,
) -> JSONResponse:
    """处理未捕获的服务端异常。"""
    request_id = getattr(request.state, "request_id", None)

    logger.exception(
        "Unhandled server exception: request_id=%s method=%s path=%s",
        request_id,
        request.method,
        request.url.path,
    )

    return JSONResponse(
        status_code=500,
        content={
            "request_id": request_id,
            "error": "INTERNAL_SERVER_ERROR",
            "message": "服务器内部错误",
        },
    )
