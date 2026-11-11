/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.time.LocalDate;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.opengamma.strata.basics.ReferenceData;
import com.opengamma.strata.calc.CalculationRules;
import com.opengamma.strata.calc.CalculationRunner;
import com.opengamma.strata.data.MarketData;
import com.opengamma.strata.examples.marketdata.ExampleMarketData;
import com.opengamma.strata.examples.marketdata.ExampleMarketDataBuilder;
import com.opengamma.strata.measure.StandardComponents;

/**
 * Wires the calculation engine once for the life of the process.
 */
@Configuration
public class FxValuationConfiguration {

  /** The only valuation date for which example market data exists. */
  static final LocalDate EXAMPLE_VALUATION_DATE = LocalDate.of(2014, 1, 22);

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
    ExampleMarketDataBuilder builder = ExampleMarketData.builder();
    MarketData marketData = builder.buildSnapshot(EXAMPLE_VALUATION_DATE);
    CalculationRules rules = CalculationRules.of(
        StandardComponents.calculationFunctions(), builder.ratesLookup(EXAMPLE_VALUATION_DATE));
    return new FxValuationService(runner, rules, marketData, ReferenceData.standard());
  }

}
