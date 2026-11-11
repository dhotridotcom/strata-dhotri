/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import java.io.IOException;
import java.math.BigDecimal;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

/**
 * A currency and amount. Accepts a decimal string or JSON number on input, always writes a decimal string.
 *
 * @param currency  the ISO-4217 currency code
 * @param amount  the amount
 */
public record MoneyDto(String currency, @JsonSerialize(using = MoneyDto.PlainDecimal.class) BigDecimal amount) {

  /** Writes a decimal as a plain (non-exponent) string. */
  static final class PlainDecimal extends JsonSerializer<BigDecimal> {
    @Override
    public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
      gen.writeString(value.toPlainString());
    }
  }

}
