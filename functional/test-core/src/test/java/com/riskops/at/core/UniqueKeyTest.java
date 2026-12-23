package com.riskops.at.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class UniqueKeyTest {

  @Test
  void createsAKeyWithPrefixTimestampSequenceAndThreadSuffix() {
    String key = UniqueKey.next("CASE");

    assertThat(key).matches("CASE-\\d{14}-\\d{4,}-T\\d{1,2}");
  }

  @Test
  void createsUniqueKeysWhenCalledConcurrently() {
    int count = 2_000;
    Set<String> keys = ConcurrentHashMap.newKeySet();

    IntStream.range(0, count)
        .parallel()
        .mapToObj(ignored -> UniqueKey.next("CASE"))
        .forEach(keys::add);

    assertThat(keys).hasSize(count);
  }
}
