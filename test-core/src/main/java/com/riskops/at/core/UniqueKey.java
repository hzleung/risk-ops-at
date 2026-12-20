package com.riskops.at.core;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

// 唯一业务键，并行隔离的地基。每个场景生成自己的标题后缀，造数和断言都带它，共享环境并行不串
public final class UniqueKey {
  private static final AtomicLong SEQ = new AtomicLong();
  private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

  private UniqueKey() {
  }

  public static String next(String prefix) {
    return "%s-%s-%04d-T%d".formatted(prefix, LocalDateTime.now().format(FMT), SEQ.incrementAndGet() % 10000,
        Thread.currentThread().threadId() % 100);
  }
}