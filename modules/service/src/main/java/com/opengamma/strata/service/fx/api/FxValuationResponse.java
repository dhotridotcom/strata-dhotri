/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import java.time.LocalDate;
import java.util.List;

/**
 * Response body of {@code POST /v1/fx/valuations}.
 *
 * @param apiVersion  the API version
 * @param valuationDate  the valuation date
 * @param results  the results, in request order
 */
public record FxValuationResponse(String apiVersion, LocalDate valuationDate, List<TradeResultDto> results) {

}
