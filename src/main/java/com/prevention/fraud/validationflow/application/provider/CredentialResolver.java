package com.prevention.fraud.validationflow.application.provider;

/** Converte a referência de credencial armazenada no segredo correspondente. A referência nunca é o segredo em si. */
public interface CredentialResolver {

	/** @throws ProviderException {@code PROVIDER_MISCONFIGURED} (não retentável) quando a referência não pode ser resolvida */
	String resolve(String ref);

}
