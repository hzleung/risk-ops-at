package com.riskops.at.suites.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.Video;
import com.riskops.at.core.Attachments;
import com.riskops.at.core.TestConfig;
import com.riskops.at.ui.PlaywrightManager;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

public class Hooks {

  private final World world;

  public Hooks(World world) {
    this.world = world;
  }

  @Before("@ui")
  public void openBrowser() {
    try {
      if (TestConfig.getBoolean("ui.video.on-failure", true)) {
        world.videoDir = Files.createTempDirectory("risk-ops-at-video-");
      }

      world.browserContext = PlaywrightManager.newContext(world.videoDir);
      world.browserContext.tracing().start(new Tracing.StartOptions()
          .setScreenshots(true)
          .setSnapshots(true)
          .setSources(true));

      world.page = world.browserContext.newPage();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to create video temp directory", e);
    }
  }

  @After("@ui")
  public void closeBrowser(Scenario scenario) {
    Path traceFile = null;
    Path videoFile = null;
    Video video = world.page == null ? null : world.page.video();

    try {
      if (world.page != null && scenario.isFailed()) {
        Attachments.bytes("Failure screenshot", "image/png", world.page.screenshot(), ".png");
      }

      if (world.browserContext != null) {
        if (scenario.isFailed()) {
          traceFile = Files.createTempFile("risk-ops-at-trace-", ".zip");

          world.browserContext.tracing().stop(
              new Tracing.StopOptions().setPath(traceFile));

          Attachments.bytes(
              "Failure trace",
              "application/zip",
              Files.readAllBytes(traceFile),
              ".zip");
        } else {
          world.browserContext.tracing().stop();
        }

        // Close the context first so Playwright finalizes the video file.
        world.browserContext.close();
        world.browserContext = null;
      }

      if (video != null) {
        videoFile = video.path();

        if (scenario.isFailed()) {
          Attachments.bytes(
              "Failure video",
              "video/webm",
              Files.readAllBytes(videoFile),
              ".webm");
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to save failure attachments", e);
    } finally {
      if (world.browserContext != null) {
        world.browserContext.close();
        world.browserContext = null;
      }

      PlaywrightManager.shutdownThread();

      deleteIfExists(traceFile);
      deleteDirectory(world.videoDir);
      world.videoDir = null;
    }
  }

  private static void deleteIfExists(Path path) {
    if (path == null) {
      return;
    }

    try {
      Files.deleteIfExists(path);
    } catch (IOException ignored) {
      // Attachment already uploaded to Allure; temp cleanup failure must not fail the test.
    }
  }

  private static void deleteDirectory(Path directory) {
    if (directory == null || Files.notExists(directory)) {
      return;
    }

    try (Stream<Path> paths = Files.walk(directory)) {
      paths.sorted(Comparator.reverseOrder())
          .forEach(Hooks::deleteIfExists);
    } catch (IOException ignored) {
      // Temp cleanup failure must not fail the test.
    }
  }
}