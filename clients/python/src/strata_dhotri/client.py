"""Synchronous HTTP client for the strata-dhotri FX valuation service."""

from __future__ import annotations

from collections.abc import Sequence
from datetime import date
from types import TracebackType

import httpx

from .errors import FieldError, ServiceUnavailable, UnexpectedResponse, ValidationError
from .models import FxForward, FxSwap, ValuationResponse, parse_response

_PATH = "/v1/fx/valuations"


class StrataClient:
    """Client for ``POST /v1/fx/valuations``. Use as a context manager or call ``close()``."""

    def __init__(
        self,
        base_url: str,
        *,
        timeout: float = 30.0,
        transport: httpx.BaseTransport | None = None,
    ) -> None:
        self._http = httpx.Client(base_url=base_url, timeout=timeout, transport=transport)

    def __enter__(self) -> StrataClient:
        return self

    def __exit__(
        self,
        exc_type: type[BaseException] | None,
        exc: BaseException | None,
        tb: TracebackType | None,
    ) -> None:
        self.close()

    def close(self) -> None:
        self._http.close()

    def value_fx(self, trades: Sequence[FxForward | FxSwap], *, valuation_date: date) -> ValuationResponse:
        """Value FX trades.

        Per-trade failures are returned in the response. Request-level failures raise
        ``ValidationError``; connection problems and 5xx raise ``ServiceUnavailable``;
        anything not matching the v1 contract raises ``UnexpectedResponse``.
        """
        payload = {
            "valuationDate": valuation_date.isoformat(),
            "measures": ["PRESENT_VALUE"],
            "trades": [t.to_json() for t in trades],
        }
        try:
            response = self._http.post(_PATH, json=payload)
        except httpx.TransportError as ex:
            raise ServiceUnavailable(f"could not reach service: {ex!r}") from ex

        if response.status_code >= 500:
            raise ServiceUnavailable(f"service error: HTTP {response.status_code}")
        if response.status_code == 400:
            raise _validation_error(response)
        if response.status_code != 200:
            raise UnexpectedResponse(f"unexpected HTTP status {response.status_code}")
        return parse_response(_json(response))


def _json(response: httpx.Response) -> object:
    try:
        return response.json()
    except ValueError as ex:
        raise UnexpectedResponse("response body is not JSON") from ex


def _validation_error(response: httpx.Response) -> ValidationError:
    body = _json(response)
    try:
        errors = tuple(FieldError(e["field"], e["code"], e["message"]) for e in body["errors"])
        detail = body.get("detail") or body.get("title") or "request rejected"
    except (KeyError, TypeError, AttributeError) as ex:
        raise UnexpectedResponse(f"HTTP 400 without a v1 problem body: {ex!r}") from ex
    return ValidationError(str(detail), errors)
