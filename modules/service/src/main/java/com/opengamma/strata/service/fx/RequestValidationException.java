/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.util.List;

import com.opengamma.strata.service.fx.api.FieldErrorDto;

/**
 * Thrown when a request fails validation.
 */
public class RequestValidationException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /** The validation errors. */
  private final transient List<FieldErrorDto> errors;

  /**
   * Creates an instance.
   *
   * @param errors  the validation errors, not empty
   */
  public RequestValidationException(List<FieldErrorDto> errors) {
    super("Request validation failed with " + errors.size() + " error(s)");
    this.errors = List.copyOf(errors);
  }

  /**
   * Gets the validation errors.
   *
   * @return the errors
   */
  public List<FieldErrorDto> getErrors() {
    return errors;
  }

}
