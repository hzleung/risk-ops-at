package com.riskops.at.core;

import java.util.Random;

import net.datafaker.Faker;

// Fixed seed for reproducibility
public final class DataFactory {
  private static final Faker FAKER = new Faker(new Random(42L));
  private DataFactory() {}

  private static Faker faker() {
    return FAKER;
  }

  /** Unique case title: high-risk validation requires at least 8 characters; the prefix guarantees length. */
  public static String uniqueCaseTitle(String prefix) {
    return prefix + "-" + UniqueKey.next("T");
  }
}
