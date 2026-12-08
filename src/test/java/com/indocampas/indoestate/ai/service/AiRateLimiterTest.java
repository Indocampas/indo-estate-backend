package com.indocampas.indoestate.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.indocampas.indoestate.ai.config.AiProperties;
import com.indocampas.indoestate.ai.repository.AiRateLimiter;

class AiRateLimiterTest {

    private final AtomicLong now = new AtomicLong(1_000_000L);
    private final AiProperties props = new AiProperties();
    private AiRateLimiter limiter;

    private void init(int perMinute, int perDay) {
        props.setRateLimitPerMinute(perMinute);
        props.setRateLimitPerDay(perDay);
        limiter = new AiRateLimiter(props, now::get);
    }

    @Test
    void allowsUpToTheMinuteLimitThenRejects() {
        init(3, 100);
        for (int i = 0; i < 3; i++)
            limiter.check("u1");
        assertThatThrownBy(() -> limiter.check("u1")).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void theMinuteWindowSlides() {
        init(2, 100);
        limiter.check("u1");
        limiter.check("u1");
        now.addAndGet(61_000);
        assertThatCode(() -> limiter.check("u1")).doesNotThrowAnyException();
    }

    @Test
    void usersAreCountedSeparately() {
        init(1, 100);
        limiter.check("u1");
        assertThatCode(() -> limiter.check("u2")).doesNotThrowAnyException();
    }

    @Test
    void dailyLimitIsEnforcedAndResetsAfterADay() {
        init(100, 3);
        for (int i = 0; i < 3; i++) {
            limiter.check("u1");
            now.addAndGet(120_000);
        }
        assertThatThrownBy(() -> limiter.check("u1")).isInstanceOf(ResponseStatusException.class);
        now.addAndGet(24L * 60 * 60 * 1000);
        assertThatCode(() -> limiter.check("u1")).doesNotThrowAnyException();
    }
}
