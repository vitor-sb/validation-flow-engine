package com.prevention.fraud.validationflow.adapter.out.credential;

import java.util.function.Function;

import com.prevention.fraud.validationflow.application.provider.CredentialResolver;
import com.prevention.fraud.validationflow.application.provider.ProviderException;

/** Lê o segredo da variável de ambiente cujo nome é a referência. */
public class EnvCredentialResolver implements CredentialResolver {

	private final Function<String, String> env;

	public EnvCredentialResolver() {
		this(System::getenv);
	}

	EnvCredentialResolver(Function<String, String> env) {
		this.env = env;
	}

	@Override
	public String resolve(String ref) {
		var value = ref == null || ref.isBlank() ? null : env.apply(ref);
		if (value == null || value.isBlank()) {
			// nem a referência nem qualquer valor entra na mensagem: ela é persistida e logada
			throw new ProviderException("PROVIDER_MISCONFIGURED", "Provider credentials could not be resolved", false);
		}
		return value;
	}

}
