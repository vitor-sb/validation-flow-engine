package com.prevention.fraud.validationflow.application.provider;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Resolve a configuração de um provider com um cache curto por processo; linha ausente ou {@code enabled=false} conta como desabilitado. */
public class ProviderConfigService {

	private record Entry(Optional<ProviderConfig> config, Instant loadedAt) {
	}

	private final ProviderConfigRepository repository;
	private final Duration ttl;
	private final Clock clock;
	private final ConcurrentHashMap<String, Entry> cache = new ConcurrentHashMap<>();

	public ProviderConfigService(ProviderConfigRepository repository, Duration ttl, Clock clock) {
		this.repository = repository;
		this.ttl = ttl;
		this.clock = clock;
	}

	/** Vazio quando o provider está desabilitado para o tenant. */
	public Optional<ProviderConfig> resolve(String tenantId, String providerKey) {
		var now = clock.instant();
		var entry = cache.compute(key(tenantId, providerKey), (k, old) ->
				old != null && old.loadedAt().plus(ttl).isAfter(now) ? old
						: new Entry(repository.find(tenantId, providerKey).filter(ProviderConfig::enabled), now));
		return entry.config();
	}

	/** Persiste a linha (o repositório audita) e descarta a entrada em cache, para este processo enxergar a mudança na hora. */
	public ProviderConfig save(ProviderConfig config) {
		var saved = new ProviderConfig(config.tenantId(), config.providerKey(), config.enabled(), config.baseUrl(),
				config.connectTimeoutMs(), config.readTimeoutMs(), config.credentialsRef(), config.callbackSecretRef(), config.updatedBy(), clock.instant());
		repository.save(saved);
		invalidate(saved.tenantId(), saved.providerKey());
		return saved;
	}

	public List<ProviderConfig> list(String tenantId) {
		return repository.findAll(tenantId);
	}

	/** Descarta a entrada em cache para a próxima consulta ler do banco. */
	public void invalidate(String tenantId, String providerKey) {
		cache.remove(key(tenantId, providerKey));
	}

	private static String key(String tenantId, String providerKey) {
		return tenantId + '\0' + providerKey;
	}

}
