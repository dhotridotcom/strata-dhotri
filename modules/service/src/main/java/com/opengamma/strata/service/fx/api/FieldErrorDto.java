/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

/**
 * A request validation error.
 *
 * @param field  the path of the offending field
 * @param code  the error code
 * @param message  the message
 */
public record FieldErrorDto(String field, String code, String message) {

}
