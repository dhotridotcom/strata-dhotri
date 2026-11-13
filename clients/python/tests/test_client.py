"""Unit tests on httpx.MockTransport with fixtures taken from the real service."""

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
    Money,
    ServiceUnavailable,
    StrataClient,
    TradeError,
    UnexpectedResponse,
    ValidationError,
)

FIXTURES = Path(__file__).parent / "fixtures"
VAL_DATE = date(2014, 1, 22)


def fixture(name: str) -> dict:
    return json.loads((FIXTURES / name).read_text())


def client_for(handler) -> StrataClient:
    return StrataClient("http://service", transport=httpx.MockTransport(handler))


def trades():
    return [
        FxForward("t1", Money("USD", "16200.00"), Money("GBP", "10000"), date(2014, 9, 14)),
        FxSwap(
            "s1",
            near=FxLeg(Money("USD", "16200"), Money("GBP", "10000"), date(2014, 6, 14)),
            far=FxLeg(Money("GBP", "10000"), Money("USD", "16230"), date(2014, 9, 14)),
        ),
    ]


# --- request building ------------------------------------------------------

def test_request_matches_the_v1_contract_fixture():
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        seen["path"] = request.url.path
        seen["method"] = request.method
        seen["body"] = json.loads(request.content)
        return httpx.Response(200, json=fixture("response_forward_swap.json"))

    with client_for(handler) as client:
        client.value_fx(trades(), valuation_date=VAL_DATE)

    assert seen["method"] == "POST" and seen["path"] == "/v1/fx/valuations"
    assert seen["body"] == fixture("request_forward_swap.json")


# --- success ----------------------------------------------------------------

def test_parses_values_as_exact_decimals_in_request_order():
    with client_for(lambda r: httpx.Response(200, json=fixture("response_forward_swap.json"))) as client:
        response = client.value_fx(trades(), valuation_date=VAL_DATE)

    assert response.api_version == "v1"
    assert response.valuation_date == VAL_DATE
    assert [r.id for r in response.results] == ["t1", "s1"]
    assert response.by_id("t1").present_value == Money("GBP", Decimal("87.13921197842137"))
    assert response.by_id("s1").unwrap().present_value.amount == Decimal("-30.640695509545292")
    with pytest.raises(KeyError):
        response.by_id("missing")


# --- per-trade failures are results, not exceptions ------------------------

def test_failing_trade_is_a_result_and_does_not_hide_the_good_one():
    with client_for(lambda r: httpx.Response(200, json=fixture("response_with_failing_trade.json"))) as client:
        response = client.value_fx(trades(), valuation_date=VAL_DATE)

    good, bad = response.results
    assert good.ok and not bad.ok
    assert bad.error is not None and "NOK" in bad.error.message
    with pytest.raises(TradeError) as info:
        bad.unwrap()
    assert info.value.trade_id == "bad"
    with pytest.raises(TradeError):
        bad.present_value


# --- request-level and transport failures raise -----------------------------

def test_400_problem_json_raises_validation_error_with_field_errors():
    body = fixture("problem_validation.json")
    with client_for(lambda r: httpx.Response(400, json=body, headers={"content-type": "application/problem+json"})) as client:
        with pytest.raises(ValidationError) as info:
            client.value_fx(trades(), valuation_date=date(2020, 1, 1))

    codes = {e.code for e in info.value.errors}
    assert {"UNSUPPORTED_VALUATION_DATE", "REQUIRED"} <= codes
    assert all(e.field for e in info.value.errors)


def test_5xx_and_connection_errors_raise_service_unavailable():
    with client_for(lambda r: httpx.Response(503)) as client:
        with pytest.raises(ServiceUnavailable):
            client.value_fx(trades(), valuation_date=VAL_DATE)

    def refuse(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectError("refused", request=request)

    with client_for(refuse) as client:
        with pytest.raises(ServiceUnavailable):
            client.value_fx(trades(), valuation_date=VAL_DATE)


# --- contract drift is detected ----------------------------------------------

@pytest.mark.parametrize(
    "response",
    [
        httpx.Response(200, json={**fixture("response_forward_swap.json"), "apiVersion": "v2"}),
        httpx.Response(200, json={"apiVersion": "v1"}),
        httpx.Response(200, content=b"not json"),
        httpx.Response(200, json=["not", "an", "object"]),
        httpx.Response(400, json={"unexpected": True}),
        httpx.Response(404),
    ],
)
def test_malformed_or_unexpected_responses_raise_unexpected_response(response):
    with client_for(lambda r: response) as client:
        with pytest.raises(UnexpectedResponse):
            client.value_fx(trades(), valuation_date=VAL_DATE)


def test_numeric_amount_on_the_wire_is_rejected():
    body = fixture("response_forward_swap.json")
    body["results"][0]["values"]["PRESENT_VALUE"][0]["amount"] = 87.139
    with client_for(lambda r: httpx.Response(200, json=body)) as client:
        with pytest.raises(UnexpectedResponse):
            client.value_fx(trades(), valuation_date=VAL_DATE)


# --- Money ----------------------------------------------------------------------

def test_money_accepts_str_int_decimal_and_rejects_float():
    assert Money("USD", "1.50").amount == Decimal("1.50")
    assert Money("USD", 7).amount == Decimal(7)
    assert Money("USD", Decimal("2.5")).amount == Decimal("2.5")
    with pytest.raises(TypeError):
        Money("USD", 1.5)
    with pytest.raises(TypeError):
        Money("USD", True)
    with pytest.raises(ValueError):
        Money("USD", "abc")
    with pytest.raises(ValueError):
        Money("USD", "NaN")


def test_money_serialises_without_exponent_or_rounding():
    assert Money("USD", Decimal("1E+3")).to_json() == {"currency": "USD", "amount": "1000"}
    assert Money("USD", "0.10").to_json()["amount"] == "0.10"
