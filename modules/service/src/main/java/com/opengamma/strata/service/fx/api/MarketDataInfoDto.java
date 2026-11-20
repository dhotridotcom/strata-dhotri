/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import java.time.LocalDate;

/**
 * Describes the market data a valuation used.
 *
 * @param quality  the weakest data quality used: REAL, PROXY or SYNTHETIC
 * @param source  a short description of where the data came from
 * @param asOf  the date the market data is valid for
 */
public record MarketDataInfoDto(String quality, String source, LocalDate asOf) {

}
