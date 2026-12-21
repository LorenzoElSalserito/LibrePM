package com.lorenzodm.librepm.util;

import java.time.Duration;

/** The wait before the next attempt of a delivery: one minute after the first failure, doubling up to six hours. */
public final class RetrySchedule {
    public static final int MAX_ATTEMPTS = 10;
    static final Duration FIRST_WAIT = Duration.ofMinutes(1);
    static final Duration LONGEST_WAIT = Duration.ofHours(6);

    private RetrySchedule() {}

    public static Duration after(int attempts) {
        Duration wait = FIRST_WAIT;
        for (int i = 1; i < attempts && wait.compareTo(LONGEST_WAIT) < 0; i++) wait = wait.multipliedBy(2);
        return wait.compareTo(LONGEST_WAIT) > 0 ? LONGEST_WAIT : wait;
    }
}
