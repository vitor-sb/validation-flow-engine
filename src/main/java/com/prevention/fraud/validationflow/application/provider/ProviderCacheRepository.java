package com.prevention.fraud.validationflow.application.provider;

import java.util.List;
import java.util.Optional;

/** Porta; toda operação é filtrada por tenant e provider. */
public interface ProviderCacheRepository {

	Optional<ProviderCacheEntry> findEntry(String tenantId, String providerKey, String operation, String requestKey);

	/** Insere ou substitui a entrada com o mesmo (tenant, provider, operation, requestKey). */
	void saveEntry(ProviderCacheEntry entry);

	/** Varredura de retenção entre tenants: apaga entradas cujo {@code validUntil} é anterior ao corte; devolve a quantidade. */
	int deleteEntriesExpiredBefore(java.time.Instant cutoff);

	Optional<ProviderCachePolicy> findPolicy(String tenantId, String providerKey, String operation);

	List<ProviderCachePolicy> findPolicies(String tenantId, String providerKey);

	/** Grava a política e uma entrada de auditoria (autor, valores) na mesma transação. */
	void savePolicy(ProviderCachePolicy policy, String actor);

}
