package com.lorenzodm.librepm.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RetryScheduleTest {

    @Test
    void oneMinuteAfterTheFirstFailureDoublingUpToSixHours() {
        assertEquals(Duration.ofMinutes(1), RetrySchedule.after(1));
        assertEquals(Duration.ofMinutes(2), RetrySchedule.after(2));
        assertEquals(Duration.ofMinutes(4), RetrySchedule.after(3));
        assertEquals(Duration.ofMinutes(256), RetrySchedule.after(9));
        assertEquals(Duration.ofHours(6), RetrySchedule.after(10));
        assertEquals(Duration.ofHours(6), RetrySchedule.after(40));
    }
}
