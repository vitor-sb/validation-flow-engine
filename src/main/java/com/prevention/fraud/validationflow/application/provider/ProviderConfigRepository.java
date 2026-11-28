package com.prevention.fraud.validationflow.application.provider;

import java.util.List;
import java.util.Optional;

/** Porta; toda operação é filtrada por tenant. */
public interface ProviderConfigRepository {

	Optional<ProviderConfig> find(String tenantId, String providerKey);

	List<ProviderConfig> findAll(String tenantId);

	/** Cria ou substitui a linha. */
	void save(ProviderConfig config);

}
