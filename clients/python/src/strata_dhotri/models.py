"""Domain types for FX valuation requests and results."""

from __future__ import annotations

import re
from dataclasses import dataclass
from datetime import date
from decimal import Decimal, InvalidOperation

from strata_dhotri.errors import TradeError, UnexpectedResponse

_CURRENCY = re.compile(r"[A-Z]{3}")


@dataclass(frozen=True)
class Money:
    """An amount in a currency.

    ``amount`` may be given as ``str``, ``int`` or ``Decimal``. ``float`` is rejected
    so that binary floating-point error never enters a request.
    """

    currency: str
    amount: Decimal

    def __post_init__(self) -> None:
        if not isinstance(self.currency, str) or not _CURRENCY.fullmatch(self.currency):
            raise ValueError(f"currency must be an uppercase 3-letter ISO-4217 code, got {self.currency!r}")
        raw = self.amount
        if isinstance(raw, bool) or isinstance(raw, float) or not isinstance(raw, (str, int, Decimal)):
            raise TypeError(f"amount must be str, int or Decimal (not {type(raw).__name__})")
        try:
            value = raw if isinstance(raw, Decimal) else Decimal(raw)
        except InvalidOperation as exc:
            raise ValueError(f"amount is not a valid decimal: {raw!r}") from exc
        if not value.is_finite():
            raise ValueError(f"amount must be finite, got {raw!r}")
        object.__setattr__(self, "amount", value)

    def to_json(self) -> dict[str, str]:
        """The wire form: amount as a plain decimal string."""
        return {"currency": self.currency, "amount": format(self.amount, "f")}


@dataclass(frozen=True)
class FxLeg:
    """One exchange of currencies on a payment date (a leg of an FX swap)."""

    receive: Money
    pay: Money
    payment_date: date

    def to_json(self) -> dict[str, object]:
        return {
            "receive": self.receive.to_json(),
            "pay": self.pay.to_json(),
            "paymentDate": self.payment_date.isoformat(),
        }


@dataclass(frozen=True)
class FxForward:
    """A single FX exchange (``FX_SINGLE``)."""

    id: str
    receive: Money
    pay: Money
    payment_date: date

    def to_json(self) -> dict[str, object]:
        return {"id": self.id, "type": "FX_SINGLE", **FxLeg(self.receive, self.pay, self.payment_date).to_json()}


@dataclass(frozen=True)
class FxSwap:
    """Two FX exchanges, near and far (``FX_SWAP``)."""

    id: str
    near: FxLeg
    far: FxLeg

    def to_json(self) -> dict[str, object]:
        return {"id": self.id, "type": "FX_SWAP", "nearLeg": self.near.to_json(), "farLeg": self.far.to_json()}


FxTrade = FxForward | FxSwap


@dataclass(frozen=True)
class TradeFailure:
    """Why one trade could not be valued."""

    code: str
    message: str


@dataclass(frozen=True)
class TradeResult:
    """The outcome for one trade: present values, or a failure."""

    id: str
    present_values: tuple[Money, ...] = ()
    error: TradeFailure | None = None

    @property
    def ok(self) -> bool:
        return self.error is None

    @property
    def present_value(self) -> Money:
        """The single present value. Contract v1 returns exactly one entry per successful trade."""
        if self.error is not None:
            raise TradeError(self.id, self.error.code, self.error.message)
        if len(self.present_values) != 1:
            raise UnexpectedResponse(
                f"trade {self.id!r} has {len(self.present_values)} present values, expected exactly 1"
            )
        return self.present_values[0]

    def unwrap(self) -> TradeResult:
        """Return this result if it succeeded, otherwise raise :class:`TradeError`."""
        if self.error is not None:
            raise TradeError(self.id, self.error.code, self.error.message)
        return self


@dataclass(frozen=True)
class MarketDataInfo:
    """Provenance of the market data behind a valuation.

    ``quality`` is ``REAL``, ``PROXY`` or ``SYNTHETIC`` (the service's own label). A
    ``SYNTHETIC`` or ``PROXY`` value is not a market quote.
    """

    quality: str
    source: str
    as_of: date


@dataclass(frozen=True)
class ValuationResponse:
    """The service's answer to one valuation request. ``results`` follow request order.

    ``market_data`` is ``None`` only when the service did not send the (additive) field.
    """

    api_version: str
    valuation_date: date
    results: tuple[TradeResult, ...]
    market_data: MarketDataInfo | None = None

    def by_id(self, trade_id: str) -> TradeResult:
        for result in self.results:
            if result.id == trade_id:
                return result
        raise KeyError(trade_id)
