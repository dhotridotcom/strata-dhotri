"""HTTP client for the strata-dhotri FX valuation service (API v1)."""

from __future__ import annotations

from collections.abc import Sequence
from datetime import date
from decimal import Decimal, InvalidOperation
from typing import Any

import httpx

from strata_dhotri.errors import FieldError, ServiceUnavailable, UnexpectedResponse, ValidationError
from strata_dhotri.models import FxTrade, MarketDataInfo, Money, TradeFailure, TradeResult, ValuationResponse

API_VERSION = "v1"
_PATH = "/v1/fx/valuations"
_MEASURE = "PRESENT_VALUE"


class StrataClient:
    """Values FX trades via the strata-dhotri service.

    The client does not calculate, round or validate financial values; the service
    is the authority. It only converts between Python domain types and the v1 contract.
    """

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

    def __exit__(self, *exc_info: object) -> None:
        self.close()

    def close(self) -> None:
        self._http.close()

    def value_fx(self, trades: Sequence[FxTrade], *, valuation_date: date) -> ValuationResponse:
        """Value FX forwards and swaps.

        Returns one result per trade, in request order. A trade the engine cannot value
        comes back as a failed :class:`TradeResult` (it does not raise).

        Raises:
            ValidationError: the service rejected the request (HTTP 400).
            ServiceUnavailable: connection problem, timeout or HTTP 5xx.
            UnexpectedResponse: the reply does not match the v1 contract.
        """
        trades = list(trades)
        payload = {
            "valuationDate": valuation_date.isoformat(),
            "measures": [_MEASURE],
            "trades": [trade.to_json() for trade in trades],
        }
        try:
            response = self._http.post(_PATH, json=payload)
        except httpx.TimeoutException as exc:
            raise ServiceUnavailable(f"request timed out: {exc}") from exc
        except httpx.TransportError as exc:
            raise ServiceUnavailable(f"could not reach the service: {exc}") from exc

        if response.status_code == 400:
            raise _validation_error(response)
        if response.status_code >= 500:
            raise ServiceUnavailable(f"service error: HTTP {response.status_code}")
        if response.status_code != 200:
            raise UnexpectedResponse(f"unexpected HTTP status {response.status_code}")
        return _parse_response(response, [trade.id for trade in trades])


def _validation_error(response: httpx.Response) -> ValidationError:
    try:
        body = response.json()
        detail = str(body.get("detail") or body.get("title") or "request validation failed")
        errors = tuple(
            FieldError(str(e["field"]), str(e["code"]), str(e["message"])) for e in body.get("errors", [])
        )
    except (ValueError, AttributeError, KeyError, TypeError) as exc:
        raise UnexpectedResponse("HTTP 400 with a body that is not the documented problem+json") from exc
    return ValidationError(detail, errors)


def _parse_response(response: httpx.Response, requested_ids: list[str]) -> ValuationResponse:
    try:
        body = response.json()
        if body["apiVersion"] != API_VERSION:
            raise UnexpectedResponse(f"unsupported apiVersion {body['apiVersion']!r}, expected {API_VERSION!r}")
        results = tuple(_parse_result(item) for item in body["results"])
        valuation_date = date.fromisoformat(body["valuationDate"])
        market_data = _parse_market_data(body.get("marketData"))
    except UnexpectedResponse:
        raise
    except (ValueError, KeyError, TypeError, AttributeError, InvalidOperation) as exc:
        raise UnexpectedResponse(f"response does not match the v1 contract: {exc!r}") from exc
    if [r.id for r in results] != requested_ids:
        raise UnexpectedResponse("result ids do not match the requested trade ids and order")
    return ValuationResponse(API_VERSION, valuation_date, results, market_data)


def _parse_market_data(item: Any) -> MarketDataInfo | None:
    if item is None:
        return None
    return MarketDataInfo(str(item["quality"]), str(item["source"]), date.fromisoformat(item["asOf"]))


def _parse_result(item: dict[str, Any]) -> TradeResult:
    trade_id = item["id"]
    if "error" in item and item["error"] is not None:
        error = item["error"]
        return TradeResult(trade_id, error=TradeFailure(str(error["code"]), str(error["message"])))
    amounts = item["values"]["PRESENT_VALUE"]
    return TradeResult(trade_id, present_values=tuple(_parse_money(m) for m in amounts))


def _parse_money(item: dict[str, Any]) -> Money:
    amount = item["amount"]
    if not isinstance(amount, str):
        raise TypeError(f"amount must be a decimal string, got {type(amount).__name__}")
    return Money(item["currency"], Decimal(amount))
