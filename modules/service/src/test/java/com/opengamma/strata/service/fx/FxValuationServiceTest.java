/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.opengamma.strata.basics.ReferenceData;
import com.opengamma.strata.basics.StandardId;
import com.opengamma.strata.basics.currency.Currency;
import com.opengamma.strata.basics.currency.CurrencyAmount;
import com.opengamma.strata.calc.CalculationRules;
import com.opengamma.strata.calc.CalculationRunner;
import com.opengamma.strata.calc.Column;
import com.opengamma.strata.calc.Results;
import com.opengamma.strata.data.MarketData;
import com.opengamma.strata.examples.marketdata.ExampleMarketData;
import com.opengamma.strata.examples.marketdata.ExampleMarketDataBuilder;
import com.opengamma.strata.measure.Measures;
import com.opengamma.strata.measure.StandardComponents;
import com.opengamma.strata.product.TradeInfo;
import com.opengamma.strata.product.fx.FxSingle;
import com.opengamma.strata.product.fx.FxSingleTrade;
import com.opengamma.strata.product.fx.FxSwap;
import com.opengamma.strata.product.fx.FxSwapTrade;
import com.opengamma.strata.service.fx.api.FxValuationRequest;
import com.opengamma.strata.service.fx.api.FxValuationResponse;
import com.opengamma.strata.service.fx.api.LegDto;
import com.opengamma.strata.service.fx.api.MoneyDto;
import com.opengamma.strata.service.fx.api.TradeDto;
import com.opengamma.strata.service.marketdata.DataQuality;
import com.opengamma.strata.service.marketdata.MarketDataSnapshot;

/**
 * Tests {@link FxValuationService}, including parity with direct use of the Strata engine.
 */
public class FxValuationServiceTest {

  private static final LocalDate DATE = LocalDate.of(2014, 1, 22);
  private static final LocalDate NEAR = LocalDate.of(2014, 6, 14);
  private static final LocalDate FAR = LocalDate.of(2014, 9, 14);

  private static CalculationRunner RUNNER;
  private static CalculationRules RULES;
  private static MarketData MARKET_DATA;
  private static FxValuationService SERVICE;

  @BeforeAll
  static void setUp() {
    RUNNER = CalculationRunner.ofMultiThreaded();
    ExampleMarketDataBuilder builder = ExampleMarketData.builder();
    MARKET_DATA = builder.buildSnapshot(DATE);
    RULES = CalculationRules.of(StandardComponents.calculationFunctions(), builder.ratesLookup(DATE));
    SERVICE = new FxValuationService(
        RUNNER,
        RULES,
        new MarketDataSnapshot(DATE, MARKET_DATA, builder.ratesLookup(DATE), DataQuality.SYNTHETIC, "test"),
        ReferenceData.standard());
  }

  @AfterAll
  static void tearDown() {
    RUNNER.close();
  }

  //-------------------------------------------------------------------------
  @Test
  void fxSingle_matchesDirectEngineCall() {
    FxSingle fx = FxSingle.of(CurrencyAmount.of(Currency.USD, 16200), CurrencyAmount.of(Currency.GBP, -10000), FAR);
    var trade = FxSingleTrade.of(TradeInfo.builder().id(StandardId.of("SERVICE", "t1")).build(), fx);
    Results direct = RUNNER.calculate(
        RULES, List.of(trade), List.of(Column.of(Measures.PRESENT_VALUE)), MARKET_DATA, ReferenceData.standard());
    CurrencyAmount expected = (CurrencyAmount) direct.get(0, 0).getValue();

    FxValuationResponse response = SERVICE.valuate(request(single("t1", "USD", "16200", "GBP", "10000", FAR)));

    var result = response.results().get(0);
    assertThat(result.error()).isNull();
    var actual = result.values().get("PRESENT_VALUE");
    assertThat(actual).containsExactly(
        new MoneyDto(expected.getCurrency().getCode(), BigDecimal.valueOf(expected.getAmount())));
  }

  @Test
  void fxSwap_matchesDirectEngineCall() {
    FxSingle near = FxSingle.of(CurrencyAmount.of(Currency.USD, 16200), CurrencyAmount.of(Currency.GBP, -10000), NEAR);
    FxSingle far = FxSingle.of(CurrencyAmount.of(Currency.GBP, 10000), CurrencyAmount.of(Currency.USD, -16230), FAR);
    var trade = FxSwapTrade.of(TradeInfo.builder().id(StandardId.of("SERVICE", "s1")).build(), FxSwap.of(near, far));
    Results direct = RUNNER.calculate(
        RULES, List.of(trade), List.of(Column.of(Measures.PRESENT_VALUE)), MARKET_DATA, ReferenceData.standard());
    CurrencyAmount expected = (CurrencyAmount) direct.get(0, 0).getValue();

    TradeDto swap = new TradeDto("s1", "FX_SWAP", null, null, null,
        new LegDto(money("USD", "16200"), money("GBP", "10000"), NEAR),
        new LegDto(money("GBP", "10000"), money("USD", "16230"), FAR));
    var result = SERVICE.valuate(request(swap)).results().get(0);

    assertThat(result.error()).isNull();
    assertThat(result.values().get("PRESENT_VALUE")).containsExactly(
        new MoneyDto(expected.getCurrency().getCode(), BigDecimal.valueOf(expected.getAmount())));
  }

  @Test
  void fxSingle_closeToFxRateConstruction() {
    // same economics as FxPricingExample trade 1, built with an FxRate; engine rounding differs only at ~1e-12
    FxSingle viaRate = FxSingle.of(
        CurrencyAmount.of(Currency.GBP, -10000),
        com.opengamma.strata.basics.currency.FxRate.of(Currency.GBP, Currency.USD, 1.62),
        FAR);
    var trade = FxSingleTrade.of(TradeInfo.builder().id(StandardId.of("SERVICE", "t1")).build(), viaRate);
    Results direct = RUNNER.calculate(
        RULES, List.of(trade), List.of(Column.of(Measures.PRESENT_VALUE)), MARKET_DATA, ReferenceData.standard());
    CurrencyAmount expected = (CurrencyAmount) direct.get(0, 0).getValue();

    var actual = SERVICE.valuate(request(single("t1", "USD", "16200", "GBP", "10000", FAR)))
        .results().get(0).values().get("PRESENT_VALUE");
    assertThat(actual).hasSize(1);
    assertThat(actual.get(0).currency()).isEqualTo(expected.getCurrency().getCode());
    assertThat(actual.get(0).amount().doubleValue())
        .isCloseTo(expected.getAmount(), org.assertj.core.data.Offset.offset(1e-6));
  }

  @Test
  void failingTrade_doesNotFailOthers() {
    // no market data exists for this currency pair
    var response = SERVICE.valuate(request(
        single("good", "USD", "16200", "GBP", "10000", FAR),
        single("bad", "ZAR", "1000", "NOK", "900", FAR)));

    assertThat(response.results().get(0).error()).isNull();
    assertThat(response.results().get(0).values()).containsKey("PRESENT_VALUE");
    assertThat(response.results().get(1).values()).isNull();
    assertThat(response.results().get(1).error()).isNotNull();
    assertThat(response.results().get(1).error().code()).isNotBlank();
  }

  //-------------------------------------------------------------------------
  @Test
  void validation_collectsAllErrors() {
    var bad = new FxValuationRequest(LocalDate.of(2020, 1, 1), List.of("DELTA"), List.of(
        new TradeDto("a", "FX_SINGLE", money("usd", "-1"), money("USD", "5"), null, null, null),
        new TradeDto("a", "FX_FORWARD", null, null, null, null, null)));

    assertThatThrownBy(() -> SERVICE.valuate(bad))
        .isInstanceOfSatisfying(RequestValidationException.class, ex -> {
          var codes = ex.getErrors().stream().map(e -> e.code()).toList();
          assertThat(codes).contains(
              "UNSUPPORTED_VALUATION_DATE", "UNSUPPORTED_MEASURE", "INVALID_CURRENCY", "NON_POSITIVE_AMOUNT",
              "REQUIRED", "DUPLICATE_ID", "UNSUPPORTED_TYPE");
        });
  }

  @Test
  void validation_sameCurrencyAndEmptyTrades() {
    assertThatThrownBy(() -> SERVICE.valuate(request(single("a", "USD", "1", "USD", "1", FAR))))
        .isInstanceOfSatisfying(RequestValidationException.class,
            ex -> assertThat(ex.getErrors()).extracting("code").contains("SAME_CURRENCY"));
    assertThatThrownBy(() -> SERVICE.valuate(request()))
        .isInstanceOfSatisfying(RequestValidationException.class,
            ex -> assertThat(ex.getErrors()).extracting("field").contains("trades"));
  }

  @Test
  void validation_swapLegsMustBeOrdered() {
    TradeDto swap = new TradeDto("s", "FX_SWAP", null, null, null,
        new LegDto(money("USD", "1"), money("GBP", "1"), FAR),
        new LegDto(money("GBP", "1"), money("USD", "1"), NEAR));
    assertThatThrownBy(() -> SERVICE.valuate(request(swap)))
        .isInstanceOfSatisfying(RequestValidationException.class,
            ex -> assertThat(ex.getErrors()).extracting("code").contains("INVALID_DATES"));
  }

  //-------------------------------------------------------------------------
  private static FxValuationRequest request(TradeDto... trades) {
    return new FxValuationRequest(DATE, List.of("PRESENT_VALUE"), List.of(trades));
  }

  private static TradeDto single(String id, String rc, String ra, String pc, String pa, LocalDate date) {
    return new TradeDto(id, "FX_SINGLE", money(rc, ra), money(pc, pa), date, null, null);
  }

  private static MoneyDto money(String currency, String amount) {
    return new MoneyDto(currency, new BigDecimal(amount));
  }

}
