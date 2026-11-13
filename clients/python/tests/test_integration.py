"""Opt-in integration test against a running service.

Run with ``STRATA_SERVICE_URL=http://localhost:8080 uv run pytest tests/test_integration.py``.
"""

import json
import os
from datetime import date
from decimal import Decimal
from pathlib import Path

import pytest

from strata_dhotri import FxForward, FxLeg, FxSwap, Money, StrataClient, ValidationError

URL = os.environ.get("STRATA_SERVICE_URL")
pytestmark = pytest.mark.skipif(not URL, reason="STRATA_SERVICE_URL not set")

FIXTURES = Path(__file__).parent / "fixtures"


def test_values_match_the_recorded_service_output():
    expected = json.loads((FIXTURES / "response_forward_swap.json").read_text())
    trades = [
        FxForward("t1", Money("USD", "16200.00"), Money("GBP", "10000"), date(2014, 9, 14)),
        FxSwap(
            "s1",
            near=FxLeg(Money("USD", "16200"), Money("GBP", "10000"), date(2014, 6, 14)),
            far=FxLeg(Money("GBP", "10000"), Money("USD", "16230"), date(2014, 9, 14)),
        ),
    ]
    with StrataClient(URL) as client:
        response = client.value_fx(trades, valuation_date=date(2014, 1, 22))

    for result, want in zip(response.results, expected["results"], strict=True):
        money = result.present_value
        wanted = want["values"]["PRESENT_VALUE"][0]
        assert money.currency == wanted["currency"]
        assert money.amount == Decimal(wanted["amount"])


def test_unsupported_valuation_date_raises_validation_error():
    trade = FxForward("t1", Money("USD", "1"), Money("GBP", "1"), date(2014, 9, 14))
    with StrataClient(URL) as client:
        with pytest.raises(ValidationError) as info:
            client.value_fx([trade], valuation_date=date(2020, 1, 1))
    assert any(e.code == "UNSUPPORTED_VALUATION_DATE" for e in info.value.errors)
