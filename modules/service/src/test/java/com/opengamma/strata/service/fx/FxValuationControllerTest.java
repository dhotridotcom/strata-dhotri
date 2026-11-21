/*
 * Copyright (C) 2026 - present by DhotriDotCom Ltd
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service.fx;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.opengamma.strata.service.ServiceApplication;

/**
 * Contract tests for {@code POST /v1/fx/valuations}.
 */
@SpringBootTest(classes = ServiceApplication.class)
@AutoConfigureMockMvc
public class FxValuationControllerTest {

  private static final String URL = "/v1/fx/valuations";

  @Autowired
  private MockMvc mvc;

  @Test
  void valid_acceptsStringAndNumberAmounts_returnsStringAmounts() throws Exception {
    String body = """
        {"valuationDate":"2026-11-19","measures":["PRESENT_VALUE"],"trades":[
          {"id":"t1","type":"FX_SINGLE",
           "receive":{"currency":"USD","amount":"16200.00"},
           "pay":{"currency":"GBP","amount":10000},
           "paymentDate":"2027-09-14"}]}""";
    mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.apiVersion").value("v1"))
        .andExpect(jsonPath("$.marketData.quality").value("SYNTHETIC"))
        .andExpect(jsonPath("$.marketData.asOf").value("2026-11-19"))
        .andExpect(jsonPath("$.results[0].id").value("t1"))
        .andExpect(jsonPath("$.results[0].error").doesNotExist())
        .andExpect(jsonPath("$.results[0].values.PRESENT_VALUE[0].currency").isString())
        .andExpect(jsonPath("$.results[0].values.PRESENT_VALUE[0].amount").isString());
  }

  @Test
  void invalid_returnsProblemJson() throws Exception {
    String body = """
        {"valuationDate":"2020-01-01","measures":["PRESENT_VALUE"],"trades":[
          {"id":"t1","type":"FX_SINGLE",
           "receive":{"currency":"USD","amount":"0"},
           "pay":{"currency":"GBP","amount":"10"},
           "paymentDate":"2027-09-14"}]}""";
    mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors[?(@.code=='UNSUPPORTED_VALUATION_DATE')]").exists())
        .andExpect(jsonPath("$.errors[?(@.code=='NON_POSITIVE_AMOUNT')].field").value("trades[0].receive.amount"));
  }

  @Test
  void unknownProperty_returnsProblemJson() throws Exception {
    mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"bogus\":1}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
  }

  @Test
  void malformedJson_returnsProblemJson() throws Exception {
    mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
  }

}
