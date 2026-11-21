/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.marketdata;

/**
 * How trustworthy a market data item is, from strongest to weakest.
 */
public enum DataQuality {

  /** An observed market quote or published fixing from the source. */
  REAL,
  /** A derived or substitute series, such as government yields adjusted by assumed spreads. */
  PROXY,
  /** An assumed, legacy or re-dated value that is not a market observation for the snapshot date. */
  SYNTHETIC;

  /**
   * Returns the weaker of this quality and the other.
   *
   * @param other  the other quality
   * @return the weaker quality
   */
  public DataQuality weakest(DataQuality other) {
    return compareTo(other) >= 0 ? this : other;
  }

}
