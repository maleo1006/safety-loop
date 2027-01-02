import json
import logging
import time
import uuid

from fastapi import Request

logger = logging.getLogger(__name__)


async def _get_body_request_id(request: Request) -> str | None:
    """读取问答请求体中的 request_id。"""

    if request.url.path != "/api/v1/ask":
        return None

    content_type = request.headers.get("content-type", "")
    if "application/json" not in content_type.lower():
        return None

    # 问答请求体很小，超过 16 KB 时不读取
    content_length = request.headers.get("content-length")
    if content_length is None:
        return None

    try:
        if int(content_length) > 16 * 1024:
            return None

        body = await request.body()
        payload = json.loads(body)

        if not isinstance(payload, dict):
            return None

        request_id = payload.get("request_id")

        if isinstance(request_id, str):
            request_id = request_id.strip()
            if 1 <= len(request_id) <= 64:
                return request_id

    except (ValueError, TypeError, json.JSONDecodeError):
        return None

    return None


async def request_logging_middleware(
        request: Request,
        call_next,
):
    # 优先使用请求头
    request_id = request.headers.get("X-Request-ID")
    if request_id:
        request_id = request_id.strip()

    if not request_id or len(request_id) > 64:
        request_id = await _get_body_request_id(request)

    # 请求头和请求体都没有有效 ID 时，由服务端生成
    if not request_id:
        request_id = str(uuid.uuid4())

    request.state.request_id = request_id

    start_time = time.perf_counter()

    logger.info(
        "Request started: request_id=%s method=%s path=%s",
        request_id,
        request.method,
        request.url.path,
    )

    try:
        response = await call_next(request)

        elapsed_ms = (time.perf_counter() - start_time) * 1000

        response.headers["X-Request-ID"] = request_id

        logger.info(
            "Request completed: request_id=%s status_code=%s elapsed_ms=%.2f",
            request_id,
            response.status_code,
            elapsed_ms,
        )

        return response

    except Exception:
        elapsed_ms = (time.perf_counter() - start_time) * 1000

        logger.exception(
            "Request failed: request_id=%s elapsed_ms=%.2f",
            request_id,
            elapsed_ms,
        )
        raise
