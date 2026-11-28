package com.prevention.fraud.validationflow.application.provider;

import java.time.Instant;

/** Configuração do provider por tenant; {@code credentialsRef} nomeia um segredo, nunca o guarda. Colunas nulas significam "usar o padrão". */
public record ProviderConfig(String tenantId, String providerKey, boolean enabled, String baseUrl,
		Integer connectTimeoutMs, Integer readTimeoutMs, String credentialsRef, String callbackSecretRef, String updatedBy,
		Instant updatedAt) {

	/** Sem segredo de callback, os callbacks são autenticados só pelo token da chamada. */
	public ProviderConfig(String tenantId, String providerKey, boolean enabled, String baseUrl, Integer connectTimeoutMs,
			Integer readTimeoutMs, String credentialsRef, String updatedBy, Instant updatedAt) {
		this(tenantId, providerKey, enabled, baseUrl, connectTimeoutMs, readTimeoutMs, credentialsRef, null, updatedBy,
				updatedAt);
	}

}
