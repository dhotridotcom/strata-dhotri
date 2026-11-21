/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.marketdata;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

import com.opengamma.strata.basics.ReferenceData;
import com.opengamma.strata.basics.currency.Currency;
import com.opengamma.strata.basics.currency.FxRate;
import com.opengamma.strata.basics.date.BusinessDayAdjustment;
import com.opengamma.strata.basics.date.BusinessDayConventions;
import com.opengamma.strata.basics.date.HolidayCalendarIds;
import com.opengamma.strata.collect.io.ResourceLocator;
import com.opengamma.strata.data.FxRateId;
import com.opengamma.strata.data.ImmutableMarketData;
import com.opengamma.strata.data.ImmutableMarketDataBuilder;
import com.opengamma.strata.loader.csv.RatesCurvesCsvLoader;
import com.opengamma.strata.market.curve.CurveId;
import com.opengamma.strata.market.curve.RatesCurveGroup;
import com.opengamma.strata.measure.rate.RatesMarketDataLookup;

/**
 * Serves the built-in Strata example curves re-dated to a recent valuation date.
 * <p>
 * The example curve files are LIBOR-era zero rates observed on 2014-01-22. Each node keeps its tenor label and its
 * rate; only the node date is regenerated from the label relative to the configured valuation date, using the
 * GBLO+USNY calendars with modified following. The rates and the GBP/USD spot are therefore <b>not</b> market data
 * for the valuation date, and the snapshot is labelled {@link DataQuality#SYNTHETIC}.
 */
public final class RolledExampleMarketDataProvider implements MarketDataProvider {

  private static final String ROOT = "example-marketdata/curves/";
  private static final String SOURCE =
      "built-in example curves observed 2014-01-22 (LIBOR-era), re-dated by tenor; GBP/USD fixed at 1.61";
  private static final double GBP_USD = 1.61;
  private static final BusinessDayAdjustment ADJUSTMENT = BusinessDayAdjustment.of(
      BusinessDayConventions.MODIFIED_FOLLOWING, HolidayCalendarIds.GBLO.combinedWith(HolidayCalendarIds.USNY));

  private final MarketDataSnapshot snapshot;

  /**
   * Creates an instance.
   *
   * @param valuationDate  the date to roll the curves to
   */
  public RolledExampleMarketDataProvider(LocalDate valuationDate) {
    this.snapshot = load(valuationDate);
  }

  @Override
  public MarketDataSnapshot snapshot() {
    return snapshot;
  }

  //-------------------------------------------------------------------------
  private static MarketDataSnapshot load(LocalDate valuationDate) {
    Path rolled = null;
    try {
      rolled = Files.createTempFile("rolled-curves", ".csv");
      Files.write(rolled, roll(valuationDate), StandardCharsets.UTF_8);
      List<RatesCurveGroup> groups = RatesCurvesCsvLoader.load(
          valuationDate,
          ResourceLocator.ofClasspath(ROOT + "groups.csv"),
          ResourceLocator.ofClasspath(ROOT + "settings.csv"),
          List.of(ResourceLocator.ofPath(rolled)));
      RatesCurveGroup group = groups.get(0);
      ImmutableMarketDataBuilder builder = ImmutableMarketData.builder(valuationDate);
      group.getDiscountCurves().forEach(
          (ccy, curve) -> builder.addValue(CurveId.of(group.getName(), curve.getName()), curve));
      group.getForwardCurves().forEach(
          (idx, curve) -> builder.addValue(CurveId.of(group.getName(), curve.getName()), curve));
      builder.addValue(FxRateId.of(Currency.GBP, Currency.USD), FxRate.of(Currency.GBP, Currency.USD, GBP_USD));
      return new MarketDataSnapshot(
          valuationDate, builder.build(), RatesMarketDataLookup.of(group), DataQuality.SYNTHETIC, SOURCE);
    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    } finally {
      if (rolled != null) {
        rolled.toFile().delete();
      }
    }
  }

  // regenerates the node date of every data row from its tenor label, keeping the rate
  private static List<String> roll(LocalDate valuationDate) throws IOException {
    List<String> lines = ResourceLocator.ofClasspath(ROOT + "2014-01-22.csv").getCharSource().readLines();
    ReferenceData refData = ReferenceData.standard();
    List<String> out = new ArrayList<>();
    for (String line : lines) {
      String[] cols = line.split(",", -1);
      boolean dataRow = cols.length >= 5 && cols[0].matches("\\d{4}-\\d{2}-\\d{2}");
      if (!dataRow) {
        out.add(line);
        continue;
      }
      String label = cols[4].trim();
      LocalDate date = "0D".equals(label) ?
          ADJUSTMENT.adjust(valuationDate.plusDays(1), refData) :
          ADJUSTMENT.adjust(valuationDate.plus(Period.parse("P" + label)), refData);
      out.add(String.join(",", valuationDate.toString(), cols[1], date.toString(), cols[3], cols[4]));
    }
    return out;
  }

}
