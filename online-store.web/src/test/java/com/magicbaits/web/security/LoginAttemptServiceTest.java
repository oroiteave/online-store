package com.magicbaits.web.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

	private Instant now = Instant.parse("2026-01-01T00:00:00Z");

	private final LoginAttemptService service = new LoginAttemptService(new Clock() {
		@Override
		public Instant instant() {
			return now;
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}
	});

	private void fail(int times) {
		for (int i = 0; i < times; i++) {
			service.failed("Ana@example.com", "1.1.1.1");
		}
	}

	@Test
	void blocksAfterFiveFailuresForThatEmailAndAddressOnly() {
		fail(4);
		assertFalse(service.isBlocked("ana@example.com", "1.1.1.1"));
		fail(1);
		assertTrue(service.isBlocked("ana@example.com", "1.1.1.1"));
		assertFalse(service.isBlocked("ana@example.com", "2.2.2.2"));
	}

	@Test
	void unblocksWithTime() {
		fail(5);
		now = now.plus(Duration.ofMinutes(16));
		assertFalse(service.isBlocked("ana@example.com", "1.1.1.1"));
		fail(1);
		assertFalse(service.isBlocked("ana@example.com", "1.1.1.1"));
	}

	@Test
	void successResetsTheCounter() {
		fail(4);
		service.succeeded("ana@example.com", "1.1.1.1");
		fail(4);
		assertFalse(service.isBlocked("ana@example.com", "1.1.1.1"));
	}
}
