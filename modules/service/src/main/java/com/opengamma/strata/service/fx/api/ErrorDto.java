/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

/**
 * A per-trade error.
 *
 * @param code  the error code
 * @param message  the message
 */
public record ErrorDto(String code, String message) {

}
