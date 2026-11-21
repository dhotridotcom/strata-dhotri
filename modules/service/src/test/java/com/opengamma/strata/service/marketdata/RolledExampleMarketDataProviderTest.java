/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.marketdata;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.opengamma.strata.basics.currency.Currency;
import com.opengamma.strata.basics.currency.FxRate;
import com.opengamma.strata.data.FxRateId;
import com.opengamma.strata.market.curve.Curve;
import com.opengamma.strata.market.curve.CurveId;

/**
 * Test {@link RolledExampleMarketDataProvider}.
 */
public class RolledExampleMarketDataProviderTest {

  private static final LocalDate DATE = LocalDate.of(2026, 11, 19);

  @Test
  void snapshot_isDatedAndLabelledSynthetic() {
    MarketDataSnapshot snapshot = new RolledExampleMarketDataProvider(DATE).snapshot();

    assertThat(snapshot.valuationDate()).isEqualTo(DATE);
    assertThat(snapshot.marketData().getValuationDate()).isEqualTo(DATE);
    assertThat(snapshot.quality()).isEqualTo(DataQuality.SYNTHETIC);
    assertThat(snapshot.source()).contains("2014-01-22");
    assertThat(snapshot.marketData().getValue(FxRateId.of(Currency.GBP, Currency.USD)))
        .isEqualTo(FxRate.of(Currency.GBP, Currency.USD, 1.61));
  }

  @Test
  void curves_keepRatesAndReachThirtyYears() {
    MarketDataSnapshot snapshot = new RolledExampleMarketDataProvider(DATE).snapshot();
    Curve usd = snapshot.marketData().getValue(CurveId.of("Default", "USD-Disc"));
    Curve gbp = snapshot.marketData().getValue(CurveId.of("Default", "GBP-Disc"));

    // 2014 zero rate at 6M is 0.001027672 and at 10Y is unchanged by re-dating (tenor, not date, drives the node)
    assertThat(usd.getParameterCount()).isEqualTo(21);
    assertThat(gbp.getParameterCount()).isEqualTo(20);
    assertThat(usd.getParameterMetadata(usd.getParameterCount() - 1).getLabel()).isEqualTo("30Y");
    assertThat(usd.getMetadata().getXValueType()).isNotNull();
    assertThat(usd.yValue(0.5)).isBetween(0.0009, 0.0012);
  }

  @Test
  void quality_weakest() {
    assertThat(DataQuality.REAL.weakest(DataQuality.PROXY)).isEqualTo(DataQuality.PROXY);
    assertThat(DataQuality.SYNTHETIC.weakest(DataQuality.REAL)).isEqualTo(DataQuality.SYNTHETIC);
    assertThat(DataQuality.REAL.weakest(DataQuality.REAL)).isEqualTo(DataQuality.REAL);
  }

}
