/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.opengamma.strata.service.fx.api.FieldErrorDto;
import com.opengamma.strata.service.fx.api.FxValuationRequest;
import com.opengamma.strata.service.fx.api.LegDto;
import com.opengamma.strata.service.fx.api.MoneyDto;
import com.opengamma.strata.service.fx.api.TradeDto;

/**
 * Deterministic validation of an FX valuation request, independent of HTTP.
 */
final class FxValuationValidator {

  static final String FX_SINGLE = "FX_SINGLE";
  static final String FX_SWAP = "FX_SWAP";
  static final String PRESENT_VALUE = "PRESENT_VALUE";

  private final LocalDate supportedValuationDate;

  FxValuationValidator(LocalDate supportedValuationDate) {
    this.supportedValuationDate = supportedValuationDate;
  }

  /**
   * Validates the request.
   *
   * @param request  the request
   * @return the errors, empty if valid
   */
  List<FieldErrorDto> validate(FxValuationRequest request) {
    List<FieldErrorDto> errors = new ArrayList<>();
    if (request == null) {
      errors.add(error("body", "REQUIRED", "request body is required"));
      return errors;
    }
    if (request.valuationDate() == null) {
      errors.add(error("valuationDate", "REQUIRED", "valuationDate is required"));
    } else if (!request.valuationDate().equals(supportedValuationDate)) {
      errors.add(error("valuationDate", "UNSUPPORTED_VALUATION_DATE",
          "only valuationDate " + supportedValuationDate + " is supported"));
    }
    if (request.measures() == null || request.measures().isEmpty()) {
      errors.add(error("measures", "REQUIRED", "at least one measure is required"));
    } else {
      for (int i = 0; i < request.measures().size(); i++) {
        if (!PRESENT_VALUE.equals(request.measures().get(i))) {
          errors.add(error("measures[" + i + "]", "UNSUPPORTED_MEASURE", "only PRESENT_VALUE is supported"));
        }
      }
    }
    if (request.trades() == null || request.trades().isEmpty()) {
      errors.add(error("trades", "REQUIRED", "at least one trade is required"));
    } else {
      Set<String> ids = new HashSet<>();
      for (int i = 0; i < request.trades().size(); i++) {
        validateTrade(request.trades().get(i), "trades[" + i + "]", ids, errors);
      }
    }
    return errors;
  }

  private void validateTrade(TradeDto trade, String path, Set<String> ids, List<FieldErrorDto> errors) {
    if (trade == null) {
      errors.add(error(path, "REQUIRED", "trade is required"));
      return;
    }
    if (trade.id() == null || trade.id().isBlank()) {
      errors.add(error(path + ".id", "REQUIRED", "id is required"));
    } else if (!ids.add(trade.id())) {
      errors.add(error(path + ".id", "DUPLICATE_ID", "duplicate trade id " + trade.id()));
    }
    if (FX_SINGLE.equals(trade.type())) {
      if (trade.nearLeg() != null || trade.farLeg() != null) {
        errors.add(error(path, "INVALID_FIELD", "nearLeg and farLeg are not allowed for FX_SINGLE"));
      }
      validateLeg(trade.receive(), trade.pay(), trade.paymentDate(), path, errors);
    } else if (FX_SWAP.equals(trade.type())) {
      if (trade.receive() != null || trade.pay() != null || trade.paymentDate() != null) {
        errors.add(error(path, "INVALID_FIELD", "receive, pay and paymentDate are not allowed for FX_SWAP"));
      }
      validateSwapLeg(trade.nearLeg(), path + ".nearLeg", errors);
      validateSwapLeg(trade.farLeg(), path + ".farLeg", errors);
      if (trade.nearLeg() != null && trade.farLeg() != null
          && trade.nearLeg().paymentDate() != null && trade.farLeg().paymentDate() != null
          && !trade.nearLeg().paymentDate().isBefore(trade.farLeg().paymentDate())) {
        errors.add(error(path, "INVALID_DATES", "nearLeg.paymentDate must be before farLeg.paymentDate"));
      }
    } else {
      errors.add(error(path + ".type", "UNSUPPORTED_TYPE", "type must be FX_SINGLE or FX_SWAP"));
    }
  }

  private void validateSwapLeg(LegDto leg, String path, List<FieldErrorDto> errors) {
    if (leg == null) {
      errors.add(error(path, "REQUIRED", "leg is required"));
    } else {
      validateLeg(leg.receive(), leg.pay(), leg.paymentDate(), path, errors);
    }
  }

  private void validateLeg(MoneyDto receive, MoneyDto pay, LocalDate date, String path, List<FieldErrorDto> errors) {
    boolean receiveOk = validateMoney(receive, path + ".receive", errors);
    boolean payOk = validateMoney(pay, path + ".pay", errors);
    if (receiveOk && payOk && receive.currency().equals(pay.currency())) {
      errors.add(error(path, "SAME_CURRENCY", "receive and pay currencies must differ"));
    }
    if (date == null) {
      errors.add(error(path + ".paymentDate", "REQUIRED", "paymentDate is required"));
    }
  }

  private boolean validateMoney(MoneyDto money, String path, List<FieldErrorDto> errors) {
    if (money == null) {
      errors.add(error(path, "REQUIRED", "value is required"));
      return false;
    }
    boolean ok = true;
    if (money.currency() == null || !money.currency().matches("[A-Z]{3}")) {
      errors.add(error(path + ".currency", "INVALID_CURRENCY", "currency must be an uppercase 3-letter ISO-4217 code"));
      ok = false;
    }
    if (money.amount() == null) {
      errors.add(error(path + ".amount", "REQUIRED", "amount is required"));
      ok = false;
    } else if (money.amount().compareTo(BigDecimal.ZERO) <= 0) {
      errors.add(error(path + ".amount", "NON_POSITIVE_AMOUNT", "amount must be positive"));
      ok = false;
    }
    return ok;
  }

  private static FieldErrorDto error(String field, String code, String message) {
    return new FieldErrorDto(field, code, message);
  }

}
