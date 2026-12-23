package com.riskops.at.core;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

// Unique business key: the foundation of parallel isolation. Each scenario generates its own title suffix for data setup and assertions, so shared-environment runs never collide.
public final class UniqueKey {
  private static final AtomicLong SEQ = new AtomicLong();
  private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

  private UniqueKey() {
  }

  public static String next(String prefix) {
    return "%s-%s-%04d-T%d".formatted(prefix, LocalDateTime.now().format(FMT), SEQ.incrementAndGet(),
        Thread.currentThread().threadId() % 100);
  }
}
