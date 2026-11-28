package com.prevention.fraud.validationflow.application.provider;

import java.time.LocalDate;
import java.util.List;

/** Regra de validade para (tenant, provider, operation); sem ela, nada é cacheado. keyFields nulo = todos os parâmetros. */
public record ProviderCachePolicy(String tenantId, String providerKey, String operation, String dataCategory,
		Integer ttlSeconds, boolean fallbackOnErrorAllowed, String justification, String owner, LocalDate reviewDate,
		List<String> keyFields) {
}
