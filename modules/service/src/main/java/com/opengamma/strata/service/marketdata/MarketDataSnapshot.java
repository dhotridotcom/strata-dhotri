/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.marketdata;

import java.time.LocalDate;
import java.util.Objects;

import com.opengamma.strata.data.MarketData;
import com.opengamma.strata.measure.rate.RatesMarketDataLookup;

/**
 * A dated set of market data with the quality and source of what it contains.
 *
 * @param valuationDate  the date the snapshot is valid for
 * @param marketData  the market data
 * @param ratesLookup  the lookup of the rates curves within the market data
 * @param quality  the weakest quality of any item in the snapshot
 * @param source  a short description of where the data came from
 */
public record MarketDataSnapshot(
    LocalDate valuationDate,
    MarketData marketData,
    RatesMarketDataLookup ratesLookup,
    DataQuality quality,
    String source) {

  /**
   * Validates the components.
   */
  public MarketDataSnapshot {
    Objects.requireNonNull(valuationDate, "valuationDate");
    Objects.requireNonNull(marketData, "marketData");
    Objects.requireNonNull(ratesLookup, "ratesLookup");
    Objects.requireNonNull(quality, "quality");
    Objects.requireNonNull(source, "source");
  }

}
