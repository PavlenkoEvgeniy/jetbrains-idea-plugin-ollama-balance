package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PollingPolicyTest {
  @Test
  public void clampsIntervalToThirtyThroughEighteenHundredSeconds() {
    assertEquals(30, PollingPolicy.clampInterval(10));
    assertEquals(30, PollingPolicy.clampInterval(30));
    assertEquals(120, PollingPolicy.clampInterval(120));
    assertEquals(1800, PollingPolicy.clampInterval(1800));
    assertEquals(1800, PollingPolicy.clampInterval(5000));
  }

  @Test
  public void backoffDoublesUntilEightTimes() {
    assertEquals(2, PollingPolicy.nextBackoffMultiplier(1));
    assertEquals(4, PollingPolicy.nextBackoffMultiplier(2));
    assertEquals(8, PollingPolicy.nextBackoffMultiplier(4));
    assertEquals(8, PollingPolicy.nextBackoffMultiplier(8));
  }

  @Test
  public void delaysAfterThreeFailuresAre240_480_960ForBase120() {
    int multiplier = 1;
    multiplier = PollingPolicy.nextBackoffMultiplier(multiplier);
    assertEquals(240, PollingPolicy.nextDelaySeconds(120, multiplier, null));
    multiplier = PollingPolicy.nextBackoffMultiplier(multiplier);
    assertEquals(480, PollingPolicy.nextDelaySeconds(120, multiplier, null));
    multiplier = PollingPolicy.nextBackoffMultiplier(multiplier);
    assertEquals(960, PollingPolicy.nextDelaySeconds(120, multiplier, null));
  }

  @Test
  public void backoffNeverExceedsEightTimesBase() {
    assertEquals(960, PollingPolicy.nextDelaySeconds(120, 16, null));
  }

  @Test
  public void retryAfterExtendsWaitBeyondBaseBackoff() {
    assertEquals(300, PollingPolicy.nextDelaySeconds(120, 1, 300L));
    assertEquals(120, PollingPolicy.nextDelaySeconds(120, 1, 30L));
    assertEquals(45, PollingPolicy.nextDelaySeconds(30, 1, 45L));
  }

  @Test
  public void retryAfterIsCappedAtFourHours() {
    assertEquals(4L * 60 * 60, PollingPolicy.nextDelaySeconds(120, 1, 10L * 60 * 60));
    assertEquals(4L * 60 * 60, PollingPolicy.nextDelaySeconds(120, 1, 24L * 60 * 60));
  }
}
