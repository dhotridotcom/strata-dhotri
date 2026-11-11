/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import java.time.LocalDate;
import java.util.List;

/**
 * Request body of {@code POST /v1/fx/valuations}.
 *
 * @param valuationDate  the valuation date
 * @param measures  the measures to calculate
 * @param trades  the trades
 */
public record FxValuationRequest(LocalDate valuationDate, List<String> measures, List<TradeDto> trades) {

}
