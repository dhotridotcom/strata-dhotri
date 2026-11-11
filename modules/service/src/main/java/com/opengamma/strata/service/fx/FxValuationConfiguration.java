/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.opengamma.strata.basics.ReferenceData;
import com.opengamma.strata.calc.CalculationRules;
import com.opengamma.strata.calc.CalculationRunner;
import com.opengamma.strata.measure.StandardComponents;

/**
 * Wires the calculation engine once for the life of the process.
 */
@Configuration
public class FxValuationConfiguration {

  /**
   * The shared calculation runner, closed on shutdown.
   *
   * @return the runner
   */
  @Bean(destroyMethod = "close")
  public CalculationRunner calculationRunner() {
    return CalculationRunner.ofMultiThreaded();
  }

  /**
   * The FX valuation use case.
   *
   * @param runner  the runner
   * @return the service
   */
  @Bean
  public FxValuationService fxValuationService(CalculationRunner runner) {
    ExampleFxMarketData data = new ExampleFxMarketData();
    CalculationRules rules = CalculationRules.of(StandardComponents.calculationFunctions(), data.ratesLookup());
    return new FxValuationService(runner, rules, data.marketData(), ReferenceData.standard());
  }

}
