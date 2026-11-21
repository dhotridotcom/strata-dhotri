/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.opengamma.strata.basics.ReferenceData;
import com.opengamma.strata.basics.StandardId;
import com.opengamma.strata.basics.currency.Currency;
import com.opengamma.strata.basics.currency.CurrencyAmount;
import com.opengamma.strata.basics.currency.MultiCurrencyAmount;
import com.opengamma.strata.calc.CalculationRules;
import com.opengamma.strata.calc.CalculationRunner;
import com.opengamma.strata.calc.Column;
import com.opengamma.strata.calc.Results;
import com.opengamma.strata.collect.result.Result;
import com.opengamma.strata.data.MarketData;
import com.opengamma.strata.measure.Measures;
import com.opengamma.strata.product.Trade;
import com.opengamma.strata.product.TradeInfo;
import com.opengamma.strata.product.fx.FxSingle;
import com.opengamma.strata.product.fx.FxSingleTrade;
import com.opengamma.strata.product.fx.FxSwap;
import com.opengamma.strata.product.fx.FxSwapTrade;
import com.opengamma.strata.service.fx.api.ErrorDto;
import com.opengamma.strata.service.fx.api.FxValuationRequest;
import com.opengamma.strata.service.fx.api.FxValuationResponse;
import com.opengamma.strata.service.fx.api.LegDto;
import com.opengamma.strata.service.fx.api.MarketDataInfoDto;
import com.opengamma.strata.service.fx.api.MoneyDto;
import com.opengamma.strata.service.fx.api.TradeDto;
import com.opengamma.strata.service.fx.api.TradeResultDto;
import com.opengamma.strata.service.marketdata.MarketDataSnapshot;

/**
 * The FX valuation use case: maps a request onto the Strata calculation engine.
 * <p>
 * This class has no dependency on HTTP or Spring. Strata pricing logic is reused unchanged.
 */
public final class FxValuationService {

  /** The API version. */
  public static final String API_VERSION = "v1";

  private static final String ID_SCHEME = "service";

  private final CalculationRunner runner;
  private final CalculationRules rules;
  private final MarketDataSnapshot snapshot;
  private final MarketData marketData;
  private final ReferenceData refData;
  private final FxValuationValidator validator;

  /**
   * Creates an instance.
   *
   * @param runner  the calculation runner, whose lifecycle is owned by the caller
   * @param rules  the calculation rules
   * @param snapshot  the market data snapshot, whose valuation date is the only one supported
   * @param refData  the reference data
   */
  public FxValuationService(
      CalculationRunner runner,
      CalculationRules rules,
      MarketDataSnapshot snapshot,
      ReferenceData refData) {

    this.runner = runner;
    this.rules = rules;
    this.snapshot = snapshot;
    this.marketData = snapshot.marketData();
    this.refData = refData;
    this.validator = new FxValuationValidator(snapshot.valuationDate());
  }

  /**
   * Values the trades in the request.
   *
   * @param request  the request
   * @return the response, with a result per trade in request order
   * @throws RequestValidationException if the request is invalid
   */
  public FxValuationResponse valuate(FxValuationRequest request) {
    var errors = validator.validate(request);
    if (!errors.isEmpty()) {
      throw new RequestValidationException(errors);
    }
    List<Trade> trades = new ArrayList<>();
    List<ErrorDto> buildErrors = new ArrayList<>();
    for (TradeDto dto : request.trades()) {
      try {
        trades.add(toTrade(dto));
        buildErrors.add(null);
      } catch (RuntimeException ex) {
        // validation passed, so the engine rejected the trade
        trades.add(null);
        buildErrors.add(new ErrorDto("INVALID_TRADE", ex.getMessage()));
      }
    }
    List<Trade> valid = trades.stream().filter(t -> t != null).toList();
    Results results = valid.isEmpty() ? null : runner.calculate(
        rules, valid, List.of(Column.of(Measures.PRESENT_VALUE)), marketData, refData);

    List<TradeResultDto> out = new ArrayList<>();
    int row = 0;
    for (int i = 0; i < request.trades().size(); i++) {
      String id = request.trades().get(i).id();
      if (trades.get(i) == null) {
        out.add(new TradeResultDto(id, null, buildErrors.get(i)));
      } else {
        out.add(toResult(id, results.get(row++, 0)));
      }
    }
    MarketDataInfoDto info = new MarketDataInfoDto(
        snapshot.quality().name(), snapshot.source(), snapshot.valuationDate());
    return new FxValuationResponse(API_VERSION, request.valuationDate(), info, out);
  }

  //-------------------------------------------------------------------------
  private TradeResultDto toResult(String id, Result<?> result) {
    if (result.isFailure()) {
      var failure = result.getFailure();
      return new TradeResultDto(id, null, new ErrorDto(failure.getReason().name(), failure.getMessage()));
    }
    // with the default 'natural' reporting currency the engine converts to a single currency;
    // a multi-currency amount is handled in case a function returns one unconverted
    Object value = result.getValue();
    Iterable<CurrencyAmount> pv = value instanceof MultiCurrencyAmount mca ? mca.getAmounts() : List.of((CurrencyAmount) value);
    List<MoneyDto> amounts = new ArrayList<>();
    for (CurrencyAmount ca : pv) {
      amounts.add(new MoneyDto(ca.getCurrency().getCode(), BigDecimal.valueOf(ca.getAmount())));
    }
    Map<String, List<MoneyDto>> values = new LinkedHashMap<>();
    values.put(FxValuationValidator.PRESENT_VALUE, amounts);
    return new TradeResultDto(id, values, null);
  }

  private Trade toTrade(TradeDto dto) {
    TradeInfo info = TradeInfo.builder().id(StandardId.of(ID_SCHEME, dto.id())).build();
    if (FxValuationValidator.FX_SINGLE.equals(dto.type())) {
      return FxSingleTrade.of(info, toFxSingle(dto.receive(), dto.pay(), dto.paymentDate()));
    }
    return FxSwapTrade.of(info, FxSwap.of(toFxSingle(dto.nearLeg()), toFxSingle(dto.farLeg())));
  }

  private static FxSingle toFxSingle(LegDto leg) {
    return toFxSingle(leg.receive(), leg.pay(), leg.paymentDate());
  }

  private static FxSingle toFxSingle(MoneyDto receive, MoneyDto pay, LocalDate paymentDate) {
    return FxSingle.of(
        CurrencyAmount.of(Currency.of(receive.currency()), receive.amount().doubleValue()),
        CurrencyAmount.of(Currency.of(pay.currency()), -pay.amount().doubleValue()),
        paymentDate);
  }

}
