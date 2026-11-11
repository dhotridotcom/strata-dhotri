/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import java.time.LocalDate;

/**
 * One FX exchange: an amount received, an amount paid and the payment date.
 *
 * @param receive  the amount received
 * @param pay  the amount paid
 * @param paymentDate  the payment date, used exactly as supplied
 */
public record LegDto(MoneyDto receive, MoneyDto pay, LocalDate paymentDate) {

}
