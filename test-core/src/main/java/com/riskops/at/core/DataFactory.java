package com.riskops.at.core;

import java.util.Random;

import net.datafaker.Faker;

// 固定种子保证可复现
public final class DataFactory {
  private static final Faker FAKER = new Faker(new Random(42L));
  private DataFactory() {}

  private static Faker faker() {
    return FAKER;
  }

  /** 唯一案件标题：高风险校验要求标题至少 8 字，前缀保证长度 */
  public static String uniqueCaseTitle(String prefix) {
    return prefix + "-" + UniqueKey.next("T");
  }
}
