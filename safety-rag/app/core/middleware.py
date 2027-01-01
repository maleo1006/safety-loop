import logging
import time
import uuid

from fastapi import Request

logger = logging.getLogger(__name__)


async def request_logging_middleware(
        request: Request,
        call_next,
):
    request_id = request.headers.get("X-Request-ID")

    if not request_id or len(request_id) > 64:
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

        final_request_id = getattr(request.state, "request_id", request_id)
        response.headers["X-Request-ID"] = final_request_id

        logger.info(
            "Request completed: request_id=%s status_code=%s elapsed_ms=%.2f",
            final_request_id,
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