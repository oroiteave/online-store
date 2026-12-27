package com.magicbaits.web.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Bloquea durante 15 minutos un par email + IP tras 5 contrasenas erroneas.
 * El estado esta en memoria: sirve para una sola instancia de la aplicacion.
 */
@Component
public class LoginAttemptService {

	static final int MAX_ATTEMPTS = 5;
	static final Duration BLOCK = Duration.ofMinutes(15);

	private record Attempts(int count, Instant last) {
	}

	private final Map<String, Attempts> failures = new ConcurrentHashMap<>();
	private final Clock clock;

	@Autowired
	public LoginAttemptService() {
		this(Clock.systemUTC());
	}

	LoginAttemptService(Clock clock) {
		this.clock = clock;
	}

	public boolean isBlocked(String email, String ip) {
		Attempts attempts = failures.get(key(email, ip));
		return attempts != null && attempts.count() >= MAX_ATTEMPTS && !expired(attempts);
	}

	public void failed(String email, String ip) {
		if (failures.size() > 10_000) {
			failures.values().removeIf(this::expired);
		}
		failures.merge(key(email, ip), new Attempts(1, clock.instant()),
				(old, one) -> expired(old) ? one : new Attempts(old.count() + 1, one.last()));
	}

	public void succeeded(String email, String ip) {
		failures.remove(key(email, ip));
	}

	private boolean expired(Attempts attempts) {
		return attempts.last().plus(BLOCK).isBefore(clock.instant());
	}

	private String key(String email, String ip) {
		return String.valueOf(email).trim().toLowerCase(Locale.ROOT) + "|" + ip;
	}
}
