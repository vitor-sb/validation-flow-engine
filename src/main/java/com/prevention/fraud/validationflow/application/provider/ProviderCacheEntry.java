package com.prevention.fraud.validationflow.application.provider;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Resposta normalizada de um provider com validade explícita; {@code requestKey} é o hash dos parâmetros, nunca o documento em claro. */
public record ProviderCacheEntry(UUID id, String tenantId, String providerKey, String operation, String requestKey,
		Map<String, Object> response, String dataCategory, Instant fetchedAt, Instant validUntil, String policyApplied) {
}
