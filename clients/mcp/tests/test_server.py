"""Unit tests: SDK in-memory client -> MCP server -> StrataClient on httpx.MockTransport."""

import json
from pathlib import Path

import httpx
import pytest
from mcp.client import Client

from strata_dhotri import StrataClient
from strata_dhotri_mcp import create_server

FIXTURE = Path(__file__).parents[2] / "python" / "tests" / "fixtures" / "valuation_response.json"
PROBLEM = Path(__file__).parents[2] / "python" / "tests" / "fixtures" / "validation_problem.json"

FORWARD = {
    "type": "FX_SINGLE",
    "id": "t1",
    "receive": {"currency": "USD", "amount": "16200.00"},
    "pay": {"currency": "GBP", "amount": "10000"},
    "payment_date": "2014-09-14",
}
SWAP = {
    "type": "FX_SWAP",
    "id": "bad",
    "near": {"receive": {"currency": "USD", "amount": "16200"}, "pay": {"currency": "NOK", "amount": "10000"},
             "payment_date": "2014-03-14"},
    "far": {"receive": {"currency": "NOK", "amount": "10000"}, "pay": {"currency": "USD", "amount": "16300"},
            "payment_date": "2014-09-14"},
}


def strata(handler) -> StrataClient:
    return StrataClient("http://service.test", transport=httpx.MockTransport(handler))


def reply(status: int, text: str):
    return lambda request: httpx.Response(status, text=text, headers={"content-type": "application/json"})


async def call(handler, arguments):
    captured = []

    def wrapped(request):
        captured.append(json.loads(request.content) if request.content else None)
        return handler(request)

    async with Client(create_server(strata(wrapped))) as client:
        return await client.call_tool("value_fx_trades", arguments), captured


async def test_tool_is_listed_read_only_with_string_amounts():
    async with Client(create_server(strata(reply(200, "{}")))) as client:
        tools = (await client.list_tools()).tools
    assert [t.name for t in tools] == ["value_fx_trades"]
    tool = tools[0]
    assert tool.annotations.read_only_hint is True
    assert tool.annotations.idempotent_hint is True
    assert tool.annotations.open_world_hint is False
    assert "not market quotes" in tool.description
    schema = json.dumps(tool.input_schema)
    assert '"MoneyIn"' in schema
    money = tool.input_schema["$defs"]["MoneyIn"]["properties"]["amount"]
    assert money["type"] == "string"


async def test_success_returns_pv_quality_label_and_per_trade_error():
    result, captured = await call(reply(200, FIXTURE.read_text()), {"trades": [FORWARD, SWAP], "valuation_date": "2014-01-22"})
    assert not result.is_error
    out = result.structured_content
    assert out["valuation_date"] == "2014-01-22"
    assert out["market_data"]["quality"] == "SYNTHETIC"
    assert "not market quotes" in out["market_data"]["warning"]
    good, bad = out["results"]
    assert good == {"id": "t1", "ok": True, "present_value": {"currency": "GBP", "amount": "87.13921197842137"},
                    "error": None}
    assert bad["ok"] is False and bad["error"]["code"] == "ERROR" and "NOK" in bad["error"]["message"]
    # the request that reached the service is the v1 contract, with string amounts
    request = captured[0]
    assert request["valuationDate"] == "2014-01-22"
    assert request["trades"][0]["receive"] == {"currency": "USD", "amount": "16200.00"}
    assert request["trades"][1]["type"] == "FX_SWAP"


async def test_missing_market_data_is_reported_as_unknown_not_dropped():
    body = json.loads(FIXTURE.read_text())
    del body["marketData"]
    result, _ = await call(reply(200, json.dumps(body)), {"trades": [FORWARD, SWAP], "valuation_date": "2014-01-22"})
    assert not result.is_error
    md = result.structured_content["market_data"]
    assert md["quality"] == "UNKNOWN" and md["warning"]


async def test_real_quality_has_no_warning():
    body = json.loads(FIXTURE.read_text())
    body["marketData"]["quality"] = "REAL"
    result, _ = await call(reply(200, json.dumps(body)), {"trades": [FORWARD, SWAP], "valuation_date": "2014-01-22"})
    assert result.structured_content["market_data"]["warning"] is None


async def test_service_400_becomes_tool_error_keeping_field_messages():
    result, _ = await call(reply(400, PROBLEM.read_text()), {"trades": [FORWARD], "valuation_date": "2020-01-01"})
    assert result.is_error
    text = result.content[0].text
    assert "valuationDate" in text and "only valuationDate 2014-01-22 is supported" in text


async def test_transport_failure_becomes_tool_error():
    def boom(request):
        raise httpx.ConnectError("refused")

    result, _ = await call(boom, {"trades": [FORWARD], "valuation_date": "2014-01-22"})
    assert result.is_error
    assert "unavailable" in result.content[0].text


async def test_http_500_becomes_tool_error():
    result, _ = await call(reply(500, "oops"), {"trades": [FORWARD], "valuation_date": "2014-01-22"})
    assert result.is_error and "unavailable" in result.content[0].text


@pytest.mark.parametrize("mutate", [
    lambda t: t["receive"].update(amount=16200.0),           # JSON number instead of string
    lambda t: t["receive"].update(currency="gbp"),           # not an ISO code
    lambda t: t.update(type="FX_OPTION"),                    # unknown trade type
    lambda t: t.update(surprise=1),                          # unknown field
])
async def test_bad_input_is_rejected_before_calling_the_service(mutate):
    called = []
    trade = json.loads(json.dumps(FORWARD))
    mutate(trade)
    async with Client(create_server(strata(lambda r: called.append(r) or httpx.Response(500)))) as client:
        result = await client.call_tool("value_fx_trades", {"trades": [trade], "valuation_date": "2014-01-22"})
    assert result.is_error
    assert not called


async def test_non_decimal_amount_string_and_empty_trades_are_tool_errors():
    bad = json.loads(json.dumps(FORWARD))
    bad["receive"]["amount"] = "lots"
    result, _ = await call(reply(500, ""), {"trades": [bad], "valuation_date": "2014-01-22"})
    assert result.is_error and "invalid trade input" in result.content[0].text
    result, _ = await call(reply(500, ""), {"trades": [], "valuation_date": "2014-01-22"})
    assert result.is_error
