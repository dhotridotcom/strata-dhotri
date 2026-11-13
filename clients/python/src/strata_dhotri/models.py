"""Request and result types. Money is always ``Decimal``; floats are rejected."""

from __future__ import annotations

from dataclasses import dataclass
from datetime import date
from decimal import Decimal, InvalidOperation
from typing import Any

from .errors import TradeError, UnexpectedResponse

API_VERSION = "v1"


def _to_decimal(value: object) -> Decimal:
    if isinstance(value, bool) or isinstance(value, float):
        raise TypeError("amount must be str, int or Decimal, not float/bool")
    if isinstance(value, Decimal):
        result = value
    elif isinstance(value, (str, int)):
        try:
            result = Decimal(value)
        except InvalidOperation as ex:
            raise ValueError(f"invalid decimal amount: {value!r}") from ex
    else:
        raise TypeError(f"amount must be str, int or Decimal, not {type(value).__name__}")
    if not result.is_finite():
        raise ValueError("amount must be finite")
    return result


@dataclass(frozen=True)
class Money:
    """A currency and an exact decimal amount."""

    currency: str
    amount: Decimal

    def __post_init__(self) -> None:
        object.__setattr__(self, "amount", _to_decimal(self.amount))

    def to_json(self) -> dict[str, str]:
        return {"currency": self.currency, "amount": format(self.amount, "f")}


@dataclass(frozen=True)
class FxLeg:
    """One exchange: an amount received, an amount paid, and the payment date."""

    receive: Money
    pay: Money
    payment_date: date

    def to_json(self) -> dict[str, Any]:
        return {
            "receive": self.receive.to_json(),
            "pay": self.pay.to_json(),
            "paymentDate": self.payment_date.isoformat(),
        }


@dataclass(frozen=True)
class FxForward:
    """An FX forward (``FX_SINGLE``)."""

    id: str
    receive: Money
    pay: Money
    payment_date: date

    def to_json(self) -> dict[str, Any]:
        return {"id": self.id, "type": "FX_SINGLE", **FxLeg(self.receive, self.pay, self.payment_date).to_json()}


@dataclass(frozen=True)
class FxSwap:
    """An FX swap (``FX_SWAP``) made of a near and a far leg."""

    id: str
    near: FxLeg
    far: FxLeg

    def to_json(self) -> dict[str, Any]:
        return {"id": self.id, "type": "FX_SWAP", "nearLeg": self.near.to_json(), "farLeg": self.far.to_json()}


@dataclass(frozen=True)
class TradeFailure:
    """A per-trade failure reported by the service."""

    code: str
    message: str


@dataclass(frozen=True)
class TradeResult:
    """The outcome for one trade: values or a failure, never both."""

    id: str
    present_values: tuple[Money, ...] = ()
    error: TradeFailure | None = None

    @property
    def ok(self) -> bool:
        return self.error is None

    @property
    def present_value(self) -> Money:
        """The single present value (v1 returns exactly one)."""
        if self.error is not None:
            raise TradeError(self.id, self.error.code, self.error.message)
        if len(self.present_values) != 1:
            raise UnexpectedResponse(
                f"trade {self.id!r}: expected exactly one PRESENT_VALUE, got {len(self.present_values)}"
            )
        return self.present_values[0]

    def unwrap(self) -> TradeResult:
        """Return self if the trade succeeded, otherwise raise ``TradeError``."""
        if self.error is not None:
            raise TradeError(self.id, self.error.code, self.error.message)
        return self


@dataclass(frozen=True)
class ValuationResponse:
    """The service response; ``results`` are in request order."""

    api_version: str
    valuation_date: date
    results: tuple[TradeResult, ...]

    def by_id(self, trade_id: str) -> TradeResult:
        for result in self.results:
            if result.id == trade_id:
                return result
        raise KeyError(trade_id)


def parse_response(body: object) -> ValuationResponse:
    """Parse a v1 response body, raising ``UnexpectedResponse`` on any mismatch."""
    try:
        if not isinstance(body, dict):
            raise TypeError("body is not an object")
        version = body["apiVersion"]
        if version != API_VERSION:
            raise UnexpectedResponse(f"unsupported apiVersion {version!r}, expected {API_VERSION!r}")
        results = tuple(_parse_result(r) for r in body["results"])
        return ValuationResponse(version, date.fromisoformat(body["valuationDate"]), results)
    except UnexpectedResponse:
        raise
    except (KeyError, TypeError, ValueError, InvalidOperation) as ex:
        raise UnexpectedResponse(f"malformed response: {ex!r}") from ex


def _parse_result(raw: dict[str, Any]) -> TradeResult:
    trade_id = raw["id"]
    error = raw.get("error")
    values = raw.get("values")
    if (error is None) == (values is None):
        raise ValueError(f"trade {trade_id!r}: exactly one of values/error expected")
    if error is not None:
        return TradeResult(trade_id, (), TradeFailure(error["code"], error["message"]))
    present = values["PRESENT_VALUE"]
    return TradeResult(trade_id, tuple(Money(m["currency"], _wire_amount(m["amount"])) for m in present))


def _wire_amount(value: object) -> str:
    if not isinstance(value, str):
        raise TypeError("amount must be a decimal string on the wire")
    return value
