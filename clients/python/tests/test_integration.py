"""Opt-in integration test against a running service.

Start the service, then run, for example::

    STRATA_SERVICE_URL=http://localhost:8080 uv run pytest tests/test_integration.py
"""

import os
from datetime import date
from decimal import Decimal

import pytest

from strata_dhotri import FxForward, FxLeg, FxSwap, Money, StrataClient, ValidationError

URL = os.environ.get("STRATA_SERVICE_URL")
pytestmark = pytest.mark.skipif(not URL, reason="STRATA_SERVICE_URL not set")

VALUATION_DATE = date(2026, 11, 19)


def test_forward_swap_and_failing_trade():
    trades = [
        FxForward("t1", Money("USD", "16200.00"), Money("GBP", 10000), date(2027, 9, 14)),
        FxSwap(
            "s1",
            near=FxLeg(Money("USD", "16200"), Money("GBP", "10000"), date(2027, 6, 14)),
            far=FxLeg(Money("GBP", "10000"), Money("USD", "16230"), date(2027, 9, 14)),
        ),
        FxForward("bad", Money("ZAR", "1000"), Money("NOK", "900"), date(2027, 9, 14)),
    ]
    with StrataClient(URL) as client:
        response = client.value_fx(trades, valuation_date=VALUATION_DATE)

    assert [r.id for r in response.results] == ["t1", "s1", "bad"]
    forward = response.by_id("t1")
    assert forward.ok
    # regression pin: service output for 2026-11-19 on the rolled (SYNTHETIC) 2014 curves, not an independent check
    assert forward.present_value == Money("GBP", Decimal("96.97887204245671"))
    assert response.by_id("s1").ok
    assert response.by_id("s1").present_value.currency in {"GBP", "USD"}
    bad = response.by_id("bad")
    assert not bad.ok
    assert "NOK" in bad.error.message


def test_validation_error_for_unsupported_date():
    forward = FxForward("t1", Money("USD", "1"), Money("GBP", "1"), date(2027, 9, 14))
    with StrataClient(URL) as client:
        with pytest.raises(ValidationError) as info:
            client.value_fx([forward], valuation_date=date(2020, 1, 1))
    assert any(e.code == "UNSUPPORTED_VALUATION_DATE" for e in info.value.errors)
