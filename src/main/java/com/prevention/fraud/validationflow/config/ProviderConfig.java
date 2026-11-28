package com.prevention.fraud.validationflow.config;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.prevention.fraud.validationflow.adapter.out.credential.EnvCredentialResolver;
import com.prevention.fraud.validationflow.adapter.out.provider.brasilapi.BrasilApiCnpjProvider;
import com.prevention.fraud.validationflow.application.provider.CredentialResolver;
import com.prevention.fraud.validationflow.application.provider.ProviderConfigRepository;
import com.prevention.fraud.validationflow.application.provider.ProviderConfigService;
import com.prevention.fraud.validationflow.application.validator.ProviderBackedValidator;
import com.prevention.fraud.validationflow.application.validator.ValidatorStrategy;

/** Registra os providers de dados externos como validators. Cada um é habilitado por tenant em {@code provider_config}; sem linha, não há chamada externa. */
@Configuration
class ProviderConfig {

	private static final String BRASILAPI_URL = "https://brasilapi.com.br/api";

	@Bean
	ProviderConfigService providerConfigService(ProviderConfigRepository repository,
			@Value("${app.providers.config-cache-ttl:PT30S}") Duration ttl) {
		return new ProviderConfigService(repository, ttl, Clock.systemUTC());
	}

	@Bean
	CredentialResolver credentialResolver() {
		return new EnvCredentialResolver();
	}

	@Bean
	BrasilApiCnpjProvider brasilApiCnpjProvider() {
		return new BrasilApiCnpjProvider(clients(BRASILAPI_URL, 2000, 5000));
	}

	@Bean
	ValidatorStrategy brasilApiCnpjValidator(BrasilApiCnpjProvider provider, ProviderConfigService configs,
			com.prevention.fraud.validationflow.application.provider.ProviderCache cache) {
		return new ProviderBackedValidator("brasilapi-cnpj", provider, configs, cache);
	}

	/**
	 * Um RestClient por combinação (baseUrl, timeouts): linha alterada gera nova chave e, portanto, um client novo.
	 * Usa timeouts reais de socket para que uma tentativa cancelada não prenda a thread; mantenha o read abaixo do timeout do nó.
	 */
	private static Function<com.prevention.fraud.validationflow.application.provider.ProviderConfig, RestClient> clients(
			String defaultUrl, int defaultConnectMs, int defaultReadMs) {
		record Settings(String baseUrl, int connectMs, int readMs) {
		}
		// ponytail: entradas antigas nunca são removidas; ok enquanto as linhas mudam pouco, coloque um limite de tamanho se mudarem muito
		var cache = new ConcurrentHashMap<Settings, RestClient>();
		return c -> cache.computeIfAbsent(new Settings(c.baseUrl() != null ? c.baseUrl() : defaultUrl,
				c.connectTimeoutMs() != null ? c.connectTimeoutMs() : defaultConnectMs,
				c.readTimeoutMs() != null ? c.readTimeoutMs() : defaultReadMs), k -> {
					var factory = new SimpleClientHttpRequestFactory();
					factory.setConnectTimeout(Duration.ofMillis(k.connectMs()));
					factory.setReadTimeout(Duration.ofMillis(k.readMs()));
					return RestClient.builder().baseUrl(k.baseUrl()).requestFactory(factory).build();
				});
	}

}
