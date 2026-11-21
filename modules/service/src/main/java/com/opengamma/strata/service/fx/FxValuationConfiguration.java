/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.opengamma.strata.basics.ReferenceData;
import com.opengamma.strata.calc.CalculationRules;
import com.opengamma.strata.calc.CalculationRunner;
import com.opengamma.strata.measure.StandardComponents;
import com.opengamma.strata.service.marketdata.MarketDataProvider;
import com.opengamma.strata.service.marketdata.MarketDataSnapshot;
import com.opengamma.strata.service.marketdata.RolledExampleMarketDataProvider;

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
   * @param provider  the market data provider
   * @return the service
   */
  @Bean
  public FxValuationService fxValuationService(CalculationRunner runner, MarketDataProvider provider) {
    MarketDataSnapshot snapshot = provider.snapshot();
    CalculationRules rules = CalculationRules.of(StandardComponents.calculationFunctions(), snapshot.ratesLookup());
    return new FxValuationService(runner, rules, snapshot, ReferenceData.standard());
  }

  /**
   * The market data provider: the built-in example curves re-dated to the configured valuation date.
   *
   * @param valuationDate  the date to roll to, property {@code strata.market-data.valuation-date}
   * @return the provider
   */
  @Bean
  public MarketDataProvider marketDataProvider(
      @Value("${strata.market-data.valuation-date}") LocalDate valuationDate) {
    return new RolledExampleMarketDataProvider(valuationDate);
  }

}
