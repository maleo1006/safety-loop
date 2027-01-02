
import asyncio
import logging

from fastapi import APIRouter, Depends, HTTPException, Request, status

from app.api.dependencies import verify_internal_api_key
from app.core.config import get_settings
from app.schemas.qa import (
    AskRequest,
    AskResponse,
    CitationResponse,
    RetrievalInfo,
)

logger = logging.getLogger(__name__)

settings = get_settings()

router = APIRouter(
    prefix="/ask",
    tags=["qa"],
    dependencies=[Depends(verify_internal_api_key)],
)



@router.post("", response_model=AskResponse)
async def ask_question(
        payload: AskRequest,
        request: Request,
) -> AskResponse:
    """施工安全规范问答接口。"""

    request_id = request.state.request_id
    rag_service = getattr(request.app.state, "rag_service", None)

    if rag_service is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="RAG service is unavailable",
        )

    try:
        answer, documents, candidate_count = await asyncio.wait_for(
            rag_service.ask_with_details(
                question=payload.question,
                top_k=payload.top_k,
            ),
            timeout=settings.request_timeout_seconds,
        )

        document_map = {
            document.metadata.get("chunk_id"): document
            for document in documents
            if document.metadata.get("chunk_id")
        }

        citations = []

        for citation in answer.citations:
            document = document_map.get(citation.chunk_id)
            if document is None:
                continue

            metadata = document.metadata
            page_start = metadata.get("printed_page_start")
            page_end = metadata.get("printed_page_end") or page_start

            citations.append(
                CitationResponse(
                    chunk_id=citation.chunk_id,
                    doc_code=metadata.get("standard_code"),
                    doc_name=metadata.get("document_name"),
                    version=metadata.get("version"),
                    clause_no=metadata.get("clause_no"),
                    page_start=page_start,
                    page_end=page_end,
                    quote=citation.quote,
                )
            )

        return AskResponse(
            request_id=request_id,
            answer=answer.answer,
            citations=citations,
            insufficient_evidence=answer.insufficient_evidence,
            retrieval=RetrievalInfo(
                strategy="vector",
                candidate_count=candidate_count,
                returned_count=len(documents),
            ),
        )

    except asyncio.TimeoutError:
        logger.warning(
            "RAG request timed out, request_id=%s timeout=%s",
            request_id,
            settings.request_timeout_seconds,
        )
        raise HTTPException(
            status_code=status.HTTP_504_GATEWAY_TIMEOUT,
            detail="RAG request timed out",
        ) from None

    except HTTPException:
        raise

    except Exception:
        logger.exception(
            "RAG question processing failed, request_id=%s",
            request_id,
        )
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="RAG service temporarily unavailable",
        ) from None

