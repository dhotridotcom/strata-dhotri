/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.marketdata;

/**
 * Supplies the market data snapshot used for valuation.
 */
public interface MarketDataProvider {

  /**
   * Gets the snapshot.
   *
   * @return the snapshot
   */
  public abstract MarketDataSnapshot snapshot();

}
