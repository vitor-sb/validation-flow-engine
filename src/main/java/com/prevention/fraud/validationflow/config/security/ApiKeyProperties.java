package com.prevention.fraud.validationflow.config.security;

import java.util.List;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** API keys estáticas; cada uma pertence a um único tenant e a um conjunto de escopos (ex.: {@code flow:write}). */
@ConfigurationProperties("app.security")
record ApiKeyProperties(List<ApiKey> apiKeys) {

	ApiKeyProperties {
		apiKeys = apiKeys == null ? List.of() : apiKeys;
	}

	/** {@code name} é um rótulo opcional para auditoria; se ausente, usa o tenant. */
	record ApiKey(String key, String tenantId, Set<String> scopes, String name) {
	}

}
