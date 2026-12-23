package com.riskops.at.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TestConfigTest {

  private static final String OVERRIDE_KEY = "app.base-url";
  private static final String BOOLEAN_KEY = "test.config.unit.boolean";
  private static final String REQUIRED_KEY = "test.config.unit.required";

  private String originalBaseUrl;
  private String originalBoolean;
  private String originalRequired;

  @BeforeEach
  void saveSystemProperties() {
    originalBaseUrl = System.getProperty(OVERRIDE_KEY);
    originalBoolean = System.getProperty(BOOLEAN_KEY);
    originalRequired = System.getProperty(REQUIRED_KEY);
  }

  @AfterEach
  void restoreSystemProperties() {
    restore(OVERRIDE_KEY, originalBaseUrl);
    restore(BOOLEAN_KEY, originalBoolean);
    restore(REQUIRED_KEY, originalRequired);
  }

  private static void restore(String key, String value) {
    if (value == null) {
      System.clearProperty(key);
    } else {
      System.setProperty(key, value);
    }
  }

  @Test
  void systemPropertyOverridesEnvironmentConfiguration() {
    System.setProperty(OVERRIDE_KEY, "https://override.example.test");

    assertThat(TestConfig.baseUrl()).isEqualTo("https://override.example.test");
  }

  @Test
  void usesProvidedDefaultWhenNoValueIsConfigured() {
    assertThat(TestConfig.get("test.config.unit.not-configured", "fallback"))
        .isEqualTo("fallback");
  }

  @Test
  void parsesBooleanSystemPropertyAndUsesDefaultWhenAbsent() {
    System.setProperty(BOOLEAN_KEY, "true");
    assertThat(TestConfig.getBoolean(BOOLEAN_KEY, false)).isTrue();

    System.clearProperty(BOOLEAN_KEY);
    assertThat(TestConfig.getBoolean(BOOLEAN_KEY, true)).isTrue();
  }

  @Test
  void requireRejectsBlankValues() {
    System.setProperty(REQUIRED_KEY, " ");

    assertThatThrownBy(() -> TestConfig.require(REQUIRED_KEY))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("Missing required config: " + REQUIRED_KEY);
  }
}
