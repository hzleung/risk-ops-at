package com.riskops.at.core;

import java.io.ByteArrayInputStream;

import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;

public final class Attachments {
  private Attachments() {
  }

  public static void text(String name, String content) {
    Allure.attachment(name, "text/plain", content, AttachmentOptions.withFileExtension(".txt"));
  }

  public static void json(String name, String json) {
    Allure.attachment(name, "application/json", json, AttachmentOptions.withFileExtension(".json"));
  }

  public static void bytes(String name, String type, byte[] content, String extension) {
    Allure.attachment(name, type, new ByteArrayInputStream(content), AttachmentOptions.withFileExtension(extension));
  }
}
