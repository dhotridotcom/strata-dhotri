"""Unit tests on httpx.MockTransport; no running service needed."""

import json
from datetime import date
from decimal import Decimal
from pathlib import Path

import httpx
import pytest

from strata_dhotri import (
    FxForward,
    FxLeg,
    FxSwap,
    MarketDataInfo,
    Money,
    ServiceUnavailable,
    StrataClient,
    TradeError,
    UnexpectedResponse,
    ValidationError,
)

FIXTURES = Path(__file__).parent / "fixtures"
VALUATION_DATE = date(2014, 1, 22)


def fixture(name: str) -> str:
    return (FIXTURES / name).read_text()


def forward(trade_id: str = "t1") -> FxForward:
    return FxForward(trade_id, Money("USD", "16200.00"), Money("GBP", 10000), date(2014, 9, 14))


def client_for(handler) -> StrataClient:
    return StrataClient("http://service.test", transport=httpx.MockTransport(handler))


def reply(status: int, text: str):
    return lambda request: httpx.Response(status, text=text, headers={"content-type": "application/json"})


# ---------------------------------------------------------------- Money

def test_money_accepts_str_int_decimal():
    assert Money("USD", "1.50").amount == Decimal("1.50")
    assert Money("USD", 3).amount == Decimal(3)
    assert Money("USD", Decimal("2.5")).amount == Decimal("2.5")


@pytest.mark.parametrize("bad", [1.5, True, None, [1]])
def test_money_rejects_non_decimal_types(bad):
    with pytest.raises(TypeError):
        Money("USD", bad)


@pytest.mark.parametrize("code", ["usd", "US", "USDX", "", None, 3])
def test_money_rejects_bad_currency(code):
    with pytest.raises(ValueError):
        Money(code, "1")


@pytest.mark.parametrize("bad", ["abc", "NaN", "Infinity"])
def test_money_rejects_invalid_amount(bad):
    with pytest.raises(ValueError):
        Money("USD", bad)


def test_money_serialises_plain_decimal_string():
    assert Money("USD", Decimal("1E+3")).to_json() == {"currency": "USD", "amount": "1000"}
    assert Money("USD", "0.000001").to_json() == {"currency": "USD", "amount": "0.000001"}


# ---------------------------------------------------------------- request

def test_request_payload_for_forward_and_swap():
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        seen["url"] = str(request.url)
        seen["body"] = json.loads(request.content)
        return httpx.Response(200, json={"apiVersion": "v1", "valuationDate": "2014-01-22", "results": [
            {"id": "t1", "values": {"PRESENT_VALUE": [{"currency": "GBP", "amount": "1"}]}},
            {"id": "s1", "values": {"PRESENT_VALUE": [{"currency": "GBP", "amount": "2"}]}},
        ]})

    swap = FxSwap(
        "s1",
        near=FxLeg(Money("USD", "16200"), Money("GBP", "10000"), date(2014, 6, 14)),
        far=FxLeg(Money("GBP", "10000"), Money("USD", "16230"), date(2014, 9, 14)),
    )
    with client_for(handler) as client:
        client.value_fx([forward(), swap], valuation_date=VALUATION_DATE)

    assert seen["url"] == "http://service.test/v1/fx/valuations"
    assert seen["body"] == {
        "valuationDate": "2014-01-22",
        "measures": ["PRESENT_VALUE"],
        "trades": [
            {"id": "t1", "type": "FX_SINGLE",
             "receive": {"currency": "USD", "amount": "16200.00"},
             "pay": {"currency": "GBP", "amount": "10000"},
             "paymentDate": "2014-09-14"},
            {"id": "s1", "type": "FX_SWAP",
             "nearLeg": {"receive": {"currency": "USD", "amount": "16200"},
                         "pay": {"currency": "GBP", "amount": "10000"}, "paymentDate": "2014-06-14"},
             "farLeg": {"receive": {"currency": "GBP", "amount": "10000"},
                        "pay": {"currency": "USD", "amount": "16230"}, "paymentDate": "2014-09-14"}},
        ],
    }


# ---------------------------------------------------------------- results

def test_success_and_per_trade_failure_do_not_raise():
    with client_for(reply(200, fixture("valuation_response.json"))) as client:
        response = client.value_fx([forward("t1"), forward("bad")], valuation_date=VALUATION_DATE)

    assert response.api_version == "v1"
    assert response.valuation_date == VALUATION_DATE
    good, bad = response.results
    assert good.ok
    assert good.present_value == Money("GBP", Decimal("87.13921197842137"))  # exact decimal, no float
    assert good.unwrap() is good
    assert not bad.ok
    assert bad.error.code == "ERROR"
    with pytest.raises(TradeError) as info:
        bad.unwrap()
    assert info.value.trade_id == "bad"
    assert "NOK" in info.value.message
    with pytest.raises(TradeError):
        bad.present_value
    assert response.by_id("bad") is bad
    with pytest.raises(KeyError):
        response.by_id("missing")
    assert response.market_data == MarketDataInfo(
        "SYNTHETIC",
        "built-in example curves observed 2014-01-22 (LIBOR-era), re-dated by tenor; GBP/USD fixed at 1.61",
        VALUATION_DATE,
    )


def test_market_data_is_none_when_the_additive_field_is_absent():
    with client_for(reply(200, valid_body())) as client:
        response = client.value_fx([forward()], valuation_date=VALUATION_DATE)
    assert response.market_data is None


def test_present_value_requires_exactly_one_entry():
    body = {"apiVersion": "v1", "valuationDate": "2014-01-22", "results": [
        {"id": "t1", "values": {"PRESENT_VALUE": [{"currency": "GBP", "amount": "1"},
                                                   {"currency": "USD", "amount": "2"}]}}]}
    with client_for(reply(200, json.dumps(body))) as client:
        result = client.value_fx([forward()], valuation_date=VALUATION_DATE).results[0]
    assert len(result.present_values) == 2
    with pytest.raises(UnexpectedResponse):
        result.present_value


# ---------------------------------------------------------------- errors

def test_400_raises_validation_error_with_field_errors():
    with client_for(reply(400, fixture("validation_problem.json"))) as client:
        with pytest.raises(ValidationError) as info:
            client.value_fx([forward()], valuation_date=date(2020, 1, 1))
    codes = [(e.field, e.code) for e in info.value.errors]
    assert ("valuationDate", "UNSUPPORTED_VALUATION_DATE") in codes
    assert ("trades", "REQUIRED") in codes
    assert "3 error(s)" in info.value.detail


def test_5xx_and_transport_errors_raise_service_unavailable():
    with client_for(reply(503, "")) as client:
        with pytest.raises(ServiceUnavailable):
            client.value_fx([forward()], valuation_date=VALUATION_DATE)

    def refuse(request):
        raise httpx.ConnectError("refused")

    with client_for(refuse) as client:
        with pytest.raises(ServiceUnavailable):
            client.value_fx([forward()], valuation_date=VALUATION_DATE)

    def slow(request):
        raise httpx.ReadTimeout("slow")

    with client_for(slow) as client:
        with pytest.raises(ServiceUnavailable):
            client.value_fx([forward()], valuation_date=VALUATION_DATE)


def valid_body(**overrides):
    body = {"apiVersion": "v1", "valuationDate": "2014-01-22", "results": [
        {"id": "t1", "values": {"PRESENT_VALUE": [{"currency": "GBP", "amount": "1.5"}]}}]}
    body.update(overrides)
    return json.dumps(body)


@pytest.mark.parametrize("status,text", [
    (200, "not json"),
    (200, valid_body(apiVersion="v2")),
    (200, valid_body(valuationDate="yesterday")),
    (200, valid_body(results=[{"id": "other", "values": {"PRESENT_VALUE": []}}])),
    (200, valid_body(results=[{"id": "t1", "values": {"PRESENT_VALUE": [{"currency": "GBP", "amount": 1.5}]}}])),
    (200, valid_body(results=[{"id": "t1"}])),
    (200, valid_body(marketData={"quality": "SYNTHETIC"})),
    (200, valid_body(marketData={"quality": "SYNTHETIC", "source": "s", "asOf": "soon"})),
    (400, "<html>"),
    (404, ""),
])
def test_contract_violations_raise_unexpected_response(status, text):
    with client_for(reply(status, text)) as client:
        with pytest.raises(UnexpectedResponse):
            client.value_fx([forward()], valuation_date=VALUATION_DATE)
