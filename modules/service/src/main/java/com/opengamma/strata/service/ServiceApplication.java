/*
 * Copyright (C) 2026 - present by the strata-dhotri contributors
 *
 * Please see distribution for license.
 */
package com.opengamma.strata.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Strata service.
 */
@SpringBootApplication(proxyBeanMethods = false)
public class ServiceApplication {

  private ServiceApplication() {
  }

  /**
   * Starts the service.
   *
   * @param args  the command line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(ServiceApplication.class, args);
  }

}
