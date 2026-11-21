"""Front-to-back: real service + the server launched as a stdio subprocess.

Opt-in: set STRATA_SERVICE_URL (a running service). Skipped otherwise.
"""

import os
import sys
from pathlib import Path

import pytest
from mcp.client import Client
from mcp.client.stdio import StdioServerParameters

URL = os.environ.get("STRATA_SERVICE_URL")
pytestmark = pytest.mark.skipif(not URL, reason="STRATA_SERVICE_URL not set")

# Pins the current snapshot; see clients/python/tests/test_integration.py. Update both with the snapshot date.
VALUATION_DATE = "2026-11-19"
FORWARD = {
    "type": "FX_SINGLE",
    "id": "t1",
    "receive": {"currency": "USD", "amount": "16200.00"},
    "pay": {"currency": "GBP", "amount": "10000"},
    "payment_date": "2027-09-14",
}


def params(env: dict[str, str]) -> StdioServerParameters:
    return StdioServerParameters(command=sys.executable, args=["-m", "strata_dhotri_mcp.server"], env=env)


async def test_forward_pv_over_stdio_is_labelled_synthetic():
    async with Client(params({"STRATA_SERVICE_URL": URL})) as client:
        result = await client.call_tool("value_fx_trades", {"trades": [FORWARD], "valuation_date": VALUATION_DATE})
    assert not result.is_error
    out = result.structured_content
    assert out["market_data"]["quality"] == "SYNTHETIC"
    assert out["market_data"]["as_of"] == VALUATION_DATE
    pv = out["results"][0]["present_value"]
    assert pv["currency"] == "GBP"
    assert isinstance(pv["amount"], str)
    assert pv["amount"] == "96.97887204245671"  # regression pin of the service's output, not an independent check


async def test_unsupported_date_is_a_tool_error_naming_the_supported_date():
    async with Client(params({"STRATA_SERVICE_URL": URL})) as client:
        result = await client.call_tool("value_fx_trades", {"trades": [FORWARD], "valuation_date": "2014-01-22"})
    assert result.is_error
    assert VALUATION_DATE in result.content[0].text


def test_server_without_service_url_fails_fast_on_stderr():
    import subprocess

    env = {k: v for k, v in os.environ.items() if k != "STRATA_SERVICE_URL"}
    proc = subprocess.run([sys.executable, "-m", "strata_dhotri_mcp.server"], env=env, capture_output=True, text=True,
                          timeout=30, cwd=Path(__file__).parent)
    assert proc.returncode == 2
    assert proc.stdout == ""
    assert "STRATA_SERVICE_URL" in proc.stderr
