"""stdio MCP server with one read-only tool, ``value_fx_trades``.

The server is a thin adapter: it converts tool arguments to the Python client's domain
types, calls the service through :class:`strata_dhotri.StrataClient`, and converts the
answer back. It does not calculate, round or validate financial values; the service is
the authority.

stdout carries the MCP protocol, so nothing here may print to it; all logging goes to stderr.
"""

from __future__ import annotations

import logging
import os
import sys
from datetime import date
from typing import Annotated, Literal

from mcp.server.mcpserver import MCPServer
from mcp.server.mcpserver.exceptions import ToolError
from mcp.types import ToolAnnotations
from pydantic import BaseModel, ConfigDict, Field, StrictStr

from strata_dhotri import (
    FxForward,
    FxLeg,
    FxSwap,
    FxTrade,
    Money,
    ServiceUnavailable,
    StrataClient,
    StrataError,
    ValidationError,
    ValuationResponse,
)

SERVICE_URL_ENV = "STRATA_SERVICE_URL"

_INSTRUCTIONS = (
    "Values FX forwards and FX swaps with the strata-dhotri service. Every result carries a "
    "marketData block. Quality SYNTHETIC or PROXY means the inputs are not market quotes, so "
    "present values must not be treated as tradable or real market values. Amounts are decimal "
    "strings; pass them as strings, never as JSON numbers."
)

_DESCRIPTION = (
    "Value FX forwards (FX_SINGLE) and FX swaps (FX_SWAP) and return present values. Read-only; "
    "no state is changed. Amounts are decimal strings (for example \"16200.00\"), currencies are "
    "ISO codes, dates are ISO yyyy-mm-dd. The service supports only the valuation date of its "
    "current market data snapshot, and a different date comes back as an error that names the "
    "supported date. The result's marketData.quality tells you where the inputs came from: "
    "SYNTHETIC and PROXY values are not market quotes. A trade the engine cannot value is "
    "returned as a result with an error; other trades in the same call are unaffected."
)


class _Input(BaseModel):
    model_config = ConfigDict(extra="forbid")


class MoneyIn(_Input):
    currency: StrictStr = Field(description="ISO 4217 code, for example GBP", pattern=r"^[A-Z]{3}$")
    amount: StrictStr = Field(description="Positive decimal as a string, for example \"10000.00\"")


class ForwardIn(_Input):
    type: Literal["FX_SINGLE"]
    id: StrictStr = Field(description="Caller-chosen id, unique within the call")
    receive: MoneyIn
    pay: MoneyIn
    payment_date: date


class LegIn(_Input):
    receive: MoneyIn
    pay: MoneyIn
    payment_date: date


class SwapIn(_Input):
    type: Literal["FX_SWAP"]
    id: StrictStr = Field(description="Caller-chosen id, unique within the call")
    near: LegIn
    far: LegIn


TradeIn = Annotated[ForwardIn | SwapIn, Field(discriminator="type")]


class MoneyOut(BaseModel):
    currency: str
    amount: str


class MarketDataOut(BaseModel):
    quality: str = Field(description="REAL, PROXY, SYNTHETIC, or UNKNOWN if the service sent no label")
    source: str
    as_of: str | None
    warning: str | None = Field(description="Set when the values are not market quotes")


class ErrorOut(BaseModel):
    code: str
    message: str


class TradeOut(BaseModel):
    id: str
    ok: bool
    present_value: MoneyOut | None
    error: ErrorOut | None


class ValuationOut(BaseModel):
    api_version: str
    valuation_date: str
    market_data: MarketDataOut
    results: list[TradeOut]


def _money(m: MoneyIn) -> Money:
    return Money(m.currency, m.amount)


def _to_trade(t: ForwardIn | SwapIn) -> FxTrade:
    if isinstance(t, ForwardIn):
        return FxForward(t.id, _money(t.receive), _money(t.pay), t.payment_date)
    return FxSwap(
        t.id,
        FxLeg(_money(t.near.receive), _money(t.near.pay), t.near.payment_date),
        FxLeg(_money(t.far.receive), _money(t.far.pay), t.far.payment_date),
    )


def _market_data(response: ValuationResponse) -> MarketDataOut:
    info = response.market_data
    if info is None:
        return MarketDataOut(
            quality="UNKNOWN",
            source="the service sent no market data label",
            as_of=None,
            warning="Market data quality is unknown; do not treat these values as market quotes.",
        )
    warning = None
    if info.quality != "REAL":
        warning = f"{info.quality} market data: these values are not market quotes."
    return MarketDataOut(quality=info.quality, source=info.source, as_of=info.as_of.isoformat(), warning=warning)


def _to_output(response: ValuationResponse) -> ValuationOut:
    results = []
    for r in response.results:
        if r.ok:
            pv = r.present_value
            results.append(
                TradeOut(id=r.id, ok=True, present_value=MoneyOut(currency=pv.currency, amount=format(pv.amount, "f")),
                         error=None)
            )
        else:
            results.append(
                TradeOut(id=r.id, ok=False, present_value=None,
                         error=ErrorOut(code=r.error.code, message=r.error.message))
            )
    return ValuationOut(
        api_version=response.api_version,
        valuation_date=response.valuation_date.isoformat(),
        market_data=_market_data(response),
        results=results,
    )


def create_server(client: StrataClient) -> MCPServer:
    """Build the MCP server around an existing client (the caller owns the client's lifecycle)."""
    server = MCPServer("strata-dhotri", instructions=_INSTRUCTIONS)

    @server.tool(
        name="value_fx_trades",
        description=_DESCRIPTION,
        annotations=ToolAnnotations(readOnlyHint=True, idempotentHint=True, openWorldHint=False),
    )
    def value_fx_trades(trades: list[TradeIn], valuation_date: date) -> ValuationOut:
        if not trades:
            raise ToolError("trades must contain at least one trade")
        try:
            domain_trades = [_to_trade(t) for t in trades]
        except (ValueError, TypeError) as exc:
            raise ToolError(f"invalid trade input: {exc}") from exc
        try:
            response = client.value_fx(domain_trades, valuation_date=valuation_date)
        except ValidationError as exc:
            raise ToolError(f"the service rejected the request:\n{exc}") from exc
        except ServiceUnavailable as exc:
            raise ToolError(f"the valuation service is unavailable: {exc}") from exc
        except StrataError as exc:
            raise ToolError(f"unexpected service response: {exc}") from exc
        try:
            return _to_output(response)
        except StrataError as exc:  # e.g. a successful trade without exactly one present value
            raise ToolError(f"unexpected service response: {exc}") from exc

    return server


def main() -> None:
    """Console entry point: run the server over stdio against ``STRATA_SERVICE_URL``."""
    logging.basicConfig(stream=sys.stderr, level=logging.INFO)
    url = os.environ.get(SERVICE_URL_ENV)
    if not url:
        print(f"{SERVICE_URL_ENV} is not set; set it to the service base URL, e.g. http://localhost:8080",
              file=sys.stderr)
        raise SystemExit(2)
    with StrataClient(url) as client:
        create_server(client).run("stdio")


if __name__ == "__main__":
    main()
