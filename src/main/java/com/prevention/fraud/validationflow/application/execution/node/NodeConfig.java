package com.prevention.fraud.validationflow.application.execution.node;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Visão tipada do {@code config} de um nó no snapshot. {@code raw} é a config dinâmica intocada, que ainda é o que
 * os validators recebem e o que o nó END persiste.
 */
public record NodeConfig(Duration timeout, String validatorType, RetryPolicy retryPolicy, Integer maxDepth, String flowKey,
		Map<String, String> inputMapping, Map<String, String> outputMapping, List<Map<String, Object>> documentGroups,
		Map<String, Object> raw) {

	/** {@code backoffExponential}: o atraso dobra a cada tentativa (limitado pelo runner) em vez de ficar fixo. */
	public record RetryPolicy(int maxAttempts, Duration delay, boolean backoffExponential) {
	}

	public static NodeConfig from(Map<String, Object> raw) {
		Map<String, Object> policy = Maps.of(raw.get("retryPolicy"));
		RetryPolicy retry = new RetryPolicy(policy.get("maxAttempts") instanceof Integer n ? n : 1,
				Duration.parse((String) policy.getOrDefault("delay", "PT0.1S")),
				"EXPONENTIAL".equals(policy.get("backoff")));
		Object groups = Maps.of(raw.get("params")).get("documentGroups");
		return new NodeConfig(raw.get("timeout") == null ? null : Duration.parse((String) raw.get("timeout")),
				(String) raw.get("validatorType"), retry, raw.get("maxDepth") instanceof Integer d ? d : null,
				(String) raw.get("flowKey"), Maps.strings(raw.get("inputMapping")), Maps.strings(raw.get("outputMapping")),
				groups == null ? null : Maps.list(groups), raw);
	}

}
