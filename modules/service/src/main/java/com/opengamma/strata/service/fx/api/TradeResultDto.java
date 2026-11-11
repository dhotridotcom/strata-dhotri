/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The result for one trade: either values or an error.
 *
 * @param id  the trade identifier
 * @param values  the measure values, keyed by measure name
 * @param error  the error, if the trade failed
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TradeResultDto(String id, Map<String, List<MoneyDto>> values, ErrorDto error) {

}
