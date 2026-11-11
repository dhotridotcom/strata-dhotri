/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.opengamma.strata.service.fx.api.FxValuationRequest;
import com.opengamma.strata.service.fx.api.FxValuationResponse;

/**
 * HTTP binding for the FX valuation use case.
 */
@RestController
@RequestMapping("/v1/fx")
public class FxValuationController {

  private final FxValuationService service;

  /**
   * Creates an instance.
   *
   * @param service  the use case
   */
  public FxValuationController(FxValuationService service) {
    this.service = service;
  }

  /**
   * Values FX trades.
   *
   * @param request  the request
   * @return the response
   */
  @PostMapping("/valuations")
  public FxValuationResponse valuate(@RequestBody FxValuationRequest request) {
    return service.valuate(request);
  }

}
