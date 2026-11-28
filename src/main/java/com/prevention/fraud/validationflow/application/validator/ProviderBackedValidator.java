package com.prevention.fraud.validationflow.application.validator;

import com.prevention.fraud.validationflow.application.provider.DataProvider;
import com.prevention.fraud.validationflow.application.provider.ProviderCache;
import com.prevention.fraud.validationflow.application.provider.ProviderConfigService;
import com.prevention.fraud.validationflow.application.provider.ProviderException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Adapta um {@link DataProvider} a um {@link ValidatorStrategy}. Config do nó ({@code params}):
 * <ul>
 * <li>{@code query}: nome do parâmetro do provider -> campo de {@code inputData} que o alimenta, ex.: {@code {"cnpj": "companyCnpj"}};</li>
 * <li>{@code expect} (opcional): campo da saída -> valor esperado, ex.: {@code {"active": true}}. A etapa
 * só tem sucesso quando todas as expectativas batem (comparadas como string); sem ele, qualquer resposta do provider é sucesso.</li>
 * </ul>
 * A configuração do provider é resolvida a cada execução por (tenant, key); linha ausente ou desabilitada falha com
 * {@code PROVIDER_DISABLED}.
 */
public class ProviderBackedValidator implements ValidatorStrategy {

	private final String key;

	private final DataProvider provider;

	private final ProviderConfigService configs;

	private final ProviderCache cache;

	public ProviderBackedValidator(String key, DataProvider provider, ProviderConfigService configs) {
		this(key, provider, configs, null);
	}

	/** {@code cache} pode ser nulo: sem consulta e sem {@code cacheStatus} na saída. */
	public ProviderBackedValidator(String key, DataProvider provider, ProviderConfigService configs, ProviderCache cache) {
		this.key = key;
		this.provider = provider;
		this.configs = configs;
		this.cache = cache;
	}

	@Override
	public String key() {
		return key;
	}

	@Override
	public ValidationResult execute(ValidationInput input) {
		var config = configs.resolve(input.tenantId(), provider.key())
				.orElseThrow(() -> new ValidatorException("PROVIDER_DISABLED", key + " is not enabled for this tenant", false));
		Map<String, Object> params = asMap(input.config().get("params"));
		Map<String, Object> query = query(key, params.get("query"), asMap(input.data().get("inputData")));
		Instant now = Instant.now();
		String operation = ProviderCache.operationOf(input.config());
		var lookup = cache == null ? null : cache.lookup(input.tenantId(), provider.key(), operation, query,
				"BYPASS".equals(input.config().get("cache")), now);
		Map<String, Object> data;
		String policy = null;
		if (lookup != null && lookup.hit()) {
			data = lookup.entry().response();
		}
		else {
			try {
				data = provider.fetch(config, query);
			}
			catch (ProviderException e) {
				throw new ValidatorException(e.code(), e.getMessage(), e.retryable());
			}
			if (cache != null) {
				policy = cache.store(input.tenantId(), provider.key(), operation, query, data, now);
			}
		}
		boolean ok = matches(params.get("expect"), data);
		return new ValidationResult(ok, lookup == null ? data : lookup.tag(data, operation, policy, now));
	}

	@Override
	public Optional<ValidationResult> fallback(ValidationInput input, String errorCode) {
		if (cache == null) {
			return Optional.empty();
		}
		Map<String, Object> params = asMap(input.config().get("params"));
		Map<String, Object> query = query(key, params.get("query"), asMap(input.data().get("inputData")));
		String operation = ProviderCache.operationOf(input.config());
		return cache.staleFallback(input.tenantId(), provider.key(), operation, query).map(l -> {
			Map<String, Object> data = l.entry().response();
			Map<String, Object> out = new LinkedHashMap<>(l.tag(data, operation, null, Instant.now()));
			out.put("fallbackReason", errorCode);
			return new ValidationResult(matches(params.get("expect"), data), out);
		});
	}

	@Override
	public Map<String, Object> schema() {
		return Map.of("type", "object", "properties", Map.of("params", Map.of("type", "object", "properties", Map.of(
				"query", Map.of("type", "object", "description", "provider parameter -> inputData field"),
				"expect", Map.of("type", "object", "description", "output field -> required value")))));
	}

	@Override
	public String providerKey() {
		return provider.key();
	}

	@Override
	public Set<String> capabilities() {
		return Set.of("EXTERNAL_PROVIDER", "RETRY", "TIMEOUT");
	}

	/** Parâmetros do provider extraídos de {@code inputData} pelo mapeamento {@code query} do nó; {@code owner} nomeia o nó nos erros. */
	public static Map<String, Object> query(String owner, Object queryConfig, Map<String, Object> inputData) {
		Map<String, Object> query = new LinkedHashMap<>();
		asMap(queryConfig).forEach((param, field) -> {
			Object value = inputData.get(String.valueOf(field));
			if (value == null) {
				throw new ValidatorException("MISSING_INPUT", "input field '" + field + "' is required by " + owner, false);
			}
			query.put(param, value);
		});
		if (query.isEmpty()) {
			throw new ValidatorException("INVALID_CONFIG", "params.query is required by " + owner, false);
		}
		return query;
	}

	/** Verdadeiro quando toda entrada de {@code expect} é igual ao campo do provider (comparados como string). */
	public static boolean matches(Object expect, Map<String, Object> data) {
		return asMap(expect).entrySet().stream()
				.allMatch(e -> String.valueOf(e.getValue()).equals(String.valueOf(data.get(e.getKey()))));
	}

	private static Map<String, Object> asMap(Object o) {
		Map<String, Object> out = new LinkedHashMap<>();
		if (o instanceof Map<?, ?> m) {
			m.forEach((k, v) -> out.put(String.valueOf(k), v));
		}
		return out;
	}

}
