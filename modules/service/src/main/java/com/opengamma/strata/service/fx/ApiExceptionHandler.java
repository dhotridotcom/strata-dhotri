/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps validation failures to RFC 9457 problem details.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

  /**
   * Handles a validation failure.
   *
   * @param ex  the exception
   * @return the problem detail
   */
  @ExceptionHandler(RequestValidationException.class)
  public ProblemDetail handle(RequestValidationException ex) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    problem.setType(URI.create("urn:strata-dhotri:problem:validation-failed"));
    problem.setTitle("Request validation failed");
    problem.setProperty("errors", ex.getErrors());
    return problem;
  }

}
