package com.prevention.fraud.validationflow.application.provider;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/** Chamada a um provider aguardando resposta. Só o hash do token de callback é guardado. */
public record ProviderCall(UUID id, String tenantId, UUID executionId, String nodeId, String providerKey,
		String externalRef, ProviderResult.Mode mode, Status status, int attempts, Instant nextPollAt, Instant deadline,
		String callbackTokenHash, Instant createdAt, Instant updatedAt, String reason) {

	public ProviderCall(UUID id, String tenantId, UUID executionId, String nodeId, String providerKey, String externalRef,
			ProviderResult.Mode mode, Status status, int attempts, Instant nextPollAt, Instant deadline,
			String callbackTokenHash, Instant createdAt, Instant updatedAt) {
		this(id, tenantId, executionId, nodeId, providerKey, externalRef, mode, status, attempts, nextPollAt, deadline,
				callbackTokenHash, createdAt, updatedAt, null);
	}

	public enum Status {
		PENDING, COMPLETED, FAILED, DEAD
	}

	private static final SecureRandom RANDOM = new SecureRandom();

	public ProviderCall withState(Status status, int attempts, Instant nextPollAt, Instant now) {
		return withState(status, attempts, nextPollAt, now, null);
	}

	/** {@code reason} diz por que a chamada está FAILED ou DEAD; nulo nos demais estados. */
	public ProviderCall withState(Status status, int attempts, Instant nextPollAt, Instant now, String reason) {
		return new ProviderCall(id, tenantId, executionId, nodeId, providerKey, externalRef, mode, status, attempts,
				nextPollAt, deadline, callbackTokenHash, createdAt, now, reason);
	}

	/** Um novo token aleatório; o chamador o entrega ao provider e não deve persisti-lo. */
	public static String newToken() {
		var b = new byte[32];
		RANDOM.nextBytes(b);
		return HexFormat.of().formatHex(b);
	}

	public static String hashToken(String token) {
		try {
			return HexFormat.of()
				.formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
