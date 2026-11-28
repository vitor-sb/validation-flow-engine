package com.prevention.fraud.validationflow.application.provider;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.prevention.fraud.validationflow.application.shared.CanonicalHash;

public class ProviderCache {

	private static final Logger log = LoggerFactory.getLogger(ProviderCache.class);

	/** Operação de um nó que não declara nenhuma. */
	public static final String OPERATION = "default";

	/** A operação declarada na config do nó, ou {@link #OPERATION}. */
	public static String operationOf(Map<String, ?> nodeConfig) {
		return nodeConfig.get("operation") instanceof String o ? o : OPERATION;
	}

	public static final String HIT = "HIT", MISS = "MISS", EXPIRED = "EXPIRED", BYPASS = "BYPASS", DISABLED = "DISABLED",
			STALE_FALLBACK = "STALE_FALLBACK";

	/** Resultado da consulta: {@code entry} só é preenchido para HIT e EXPIRED. */
	public record Lookup(String status, ProviderCacheEntry entry) {

		public boolean hit() {
			return HIT.equals(status);
		}

		/** Cópia de {@code out} com {@code cacheStatus}, {@code cacheOperation}, {@code cacheAgeSeconds} e, quando houve, {@code cachePolicy}. */
		public Map<String, Object> tag(Map<String, Object> out, String operation, String policy, Instant now) {
			Map<String, Object> tagged = new LinkedHashMap<>(out);
			tagged.put("cacheStatus", status);
			tagged.put("cacheOperation", operation);
			tagged.put("cacheAgeSeconds", entry == null ? 0 : Math.max(0, Duration.between(entry.fetchedAt(), now).toSeconds()));
			String applied = entry != null ? entry.policyApplied() : policy;
			if (applied != null) {
				tagged.put("cachePolicy", applied);
			}
			return tagged;
		}

	}

	private final ProviderCacheRepository repository;
	private final CachePolicyService policies;
	private final Duration negativeTtl;
	private final ProviderMetrics metrics;
	private final Map<String, DataProvider> providers;

	public ProviderCache(ProviderCacheRepository repository, CachePolicyService policies, Duration negativeTtl) {
		this(repository, policies, negativeTtl, ProviderMetrics.NONE);
	}

	public ProviderCache(ProviderCacheRepository repository, CachePolicyService policies, Duration negativeTtl,
			ProviderMetrics metrics) {
		this(repository, policies, negativeTtl, metrics, Map.of());
	}

	/** @param providers por chave; cada um pode normalizar os parâmetros que identificam uma entrada ({@link DataProvider#cacheKeyParams}) */
	public ProviderCache(ProviderCacheRepository repository, CachePolicyService policies, Duration negativeTtl,
			ProviderMetrics metrics, Map<String, DataProvider> providers) {
		this.providers = providers;
		this.metrics = metrics;
		this.repository = repository;
		this.policies = policies;
		this.negativeTtl = negativeTtl;
	}

	/** Hash dos parâmetros canônicos; os valores em claro nunca são guardados. */
	public static String requestKey(Map<String, ?> params) {
		return CanonicalHash.sha256(params);
	}

	/**
	 * Hash dos parâmetros (já normalizados pelo adapter) indicados em {@code keyFields} da política (todos, se nulo). Devolve vazio, com um
	 * aviso que cita o campo (nunca o valor), se faltar algum campo da chave: uma chave parcial nunca é montada.
	 */
	private Optional<String> keyOf(String providerKey, String operation, ProviderCachePolicy policy, Map<String, ?> raw) {
		var provider = providers.get(providerKey);
		Map<String, ?> params = provider == null ? raw : provider.cacheKeyParams(new LinkedHashMap<>(raw));
		if (policy == null || policy.keyFields() == null) {
			return Optional.of(requestKey(params));
		}
		Map<String, Object> key = new LinkedHashMap<>();
		for (String field : policy.keyFields()) {
			if (!params.containsKey(field)) {
				log.warn("cache disabled for provider={} operation={}: key field '{}' is missing", providerKey, operation, field);
				return Optional.empty();
			}
			key.put(field, params.get(field));
		}
		return Optional.of(requestKey(key));
	}

	public Optional<ProviderCacheEntry> find(String tenantId, String providerKey, String operation,
			Map<String, ?> params) {
		var policy = policies.resolve(tenantId, providerKey, operation).orElse(null);
		return find(tenantId, providerKey, operation, policy, params);
	}

	private Optional<ProviderCacheEntry> find(String tenantId, String providerKey, String operation,
			ProviderCachePolicy policy, Map<String, ?> params) {
		return keyOf(providerKey, operation, policy, params)
			.flatMap(k -> repository.findEntry(tenantId, providerKey, operation, k));
	}

	/** BYPASS pula a leitura (a resposta nova ainda atualiza a entrada); sem política, o status é DISABLED. */
	public Lookup lookup(String tenantId, String providerKey, String operation, Map<String, ?> params, boolean bypass,
			Instant now) {
		if (bypass) {
			metrics.cache(providerKey, "bypass");
			return new Lookup(BYPASS, null);
		}
		var policy = policies.resolve(tenantId, providerKey, operation);
		if (policy.isEmpty()) {
			return new Lookup(DISABLED, null);
		}
		var key = keyOf(providerKey, operation, policy.get(), params);
		if (key.isEmpty()) {
			return new Lookup(DISABLED, null);
		}
		var entry = repository.findEntry(tenantId, providerKey, operation, key.get());
		if (entry.isEmpty()) {
			metrics.cache(providerKey, "miss");
			return new Lookup(MISS, null);
		}
		var lookup = new Lookup(entry.get().validUntil().isAfter(now) ? HIT : EXPIRED, entry.get());
		metrics.cache(providerKey, lookup.status().toLowerCase());
		return lookup;
	}

	/**
	 * A resposta guardada para servir, marcada como STALE_FALLBACK, quando o provider falhou de vez: só se a política permitir
	 * {@code fallbackOnErrorAllowed} e existir uma entrada (válida ou vencida). O chamador deve registrar o motivo da falha.
	 */
	public Optional<Lookup> staleFallback(String tenantId, String providerKey, String operation, Map<String, ?> params) {
		var policy = policies.resolve(tenantId, providerKey, operation).filter(ProviderCachePolicy::fallbackOnErrorAllowed);
		if (policy.isEmpty()) {
			return Optional.empty();
		}
		return find(tenantId, providerKey, operation, policy.get(), params).map(e -> {
			metrics.cache(providerKey, "stale_fallback");
			return new Lookup(STALE_FALLBACK, e);
		});
	}

	/**
	 * Guarda a resposta só se uma política cacheável valer para (tenant, provider, operation); devolve o rótulo da
	 * política aplicada, ou nulo se nada foi guardado. Uma resposta {@code found:false} vive no máximo {@code negativeTtl}.
	 */
	public String store(String tenantId, String providerKey, String operation, Map<String, ?> params,
			Map<String, Object> response, Instant now) {
		var policy = policies.resolve(tenantId, providerKey, operation);
		if (policy.isEmpty()) {
			return null;
		}
		var p = policy.get();
		var key = keyOf(providerKey, operation, p, params);
		if (key.isEmpty()) {
			return null;
		}
		long ttl = p.ttlSeconds();
		if (Boolean.FALSE.equals(response.get("found"))) {
			ttl = Math.min(ttl, negativeTtl.toSeconds());
		}
		repository.saveEntry(new ProviderCacheEntry(UUID.randomUUID(), tenantId, providerKey, operation,
				key.get(), response, p.dataCategory(), now, now.plusSeconds(ttl), p.dataCategory()));
		return p.dataCategory();
	}

}
