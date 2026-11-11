/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.time.LocalDate;
import java.util.List;

import com.opengamma.strata.basics.currency.Currency;
import com.opengamma.strata.basics.currency.FxRate;
import com.opengamma.strata.collect.io.ResourceLocator;
import com.opengamma.strata.data.FxRateId;
import com.opengamma.strata.data.ImmutableMarketData;
import com.opengamma.strata.data.ImmutableMarketDataBuilder;
import com.opengamma.strata.data.MarketData;
import com.opengamma.strata.loader.csv.RatesCurvesCsvLoader;
import com.opengamma.strata.market.curve.CurveId;
import com.opengamma.strata.market.curve.RatesCurveGroup;
import com.opengamma.strata.measure.rate.RatesMarketDataLookup;

/**
 * The built-in market data snapshot used by the first service slice.
 * <p>
 * The curve files are copies of the Strata example data for 2014-01-22 and the GBP/USD rate is the
 * value used by the Strata examples. Only data needed for FX valuation is included.
 */
final class ExampleFxMarketData {

  /** The only valuation date for which data exists. */
  static final LocalDate VALUATION_DATE = LocalDate.of(2014, 1, 22);

  private static final String ROOT = "example-marketdata/curves/";
  private static final double GBP_USD = 1.61;

  private final RatesCurveGroup group;

  /**
   * Loads the snapshot from the classpath.
   */
  ExampleFxMarketData() {
    List<RatesCurveGroup> groups = RatesCurvesCsvLoader.load(
        VALUATION_DATE,
        ResourceLocator.ofClasspath(ROOT + "groups.csv"),
        ResourceLocator.ofClasspath(ROOT + "settings.csv"),
        List.of(ResourceLocator.ofClasspath(ROOT + "2014-01-22.csv")));
    this.group = groups.get(0);
  }

  /**
   * Gets the market data.
   *
   * @return the market data
   */
  MarketData marketData() {
    ImmutableMarketDataBuilder builder = ImmutableMarketData.builder(VALUATION_DATE);
    group.getDiscountCurves().forEach(
        (ccy, curve) -> builder.addValue(CurveId.of(group.getName(), curve.getName()), curve));
    group.getForwardCurves().forEach(
        (idx, curve) -> builder.addValue(CurveId.of(group.getName(), curve.getName()), curve));
    builder.addValue(FxRateId.of(Currency.GBP, Currency.USD), FxRate.of(Currency.GBP, Currency.USD, GBP_USD));
    return builder.build();
  }

  /**
   * Gets the rates lookup.
   *
   * @return the lookup
   */
  RatesMarketDataLookup ratesLookup() {
    return RatesMarketDataLookup.of(group);
  }

}
