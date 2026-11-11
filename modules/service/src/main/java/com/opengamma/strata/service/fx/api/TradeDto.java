/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx.api;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * An FX trade request, either {@code FX_SINGLE} or {@code FX_SWAP}.
 * <p>
 * For {@code FX_SINGLE}, {@code receive}, {@code pay} and {@code paymentDate} apply.
 * For {@code FX_SWAP}, {@code nearLeg} and {@code farLeg} apply.
 *
 * @param id  the trade identifier, unique within the request
 * @param type  the trade type
 * @param receive  the amount received (FX_SINGLE)
 * @param pay  the amount paid (FX_SINGLE)
 * @param paymentDate  the payment date (FX_SINGLE)
 * @param nearLeg  the near leg (FX_SWAP)
 * @param farLeg  the far leg (FX_SWAP)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TradeDto(
    String id,
    String type,
    MoneyDto receive,
    MoneyDto pay,
    java.time.LocalDate paymentDate,
    LegDto nearLeg,
    LegDto farLeg) {

}
