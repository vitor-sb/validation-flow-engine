package com.prevention.fraud.validationflow.domain.execution;

import java.time.Instant;
import java.util.Map;

/** Uma tentativa de um nó em uma execução. */
public record NodeExecution(String nodeId, String nodeType, int attempt, String status, Map<String, Object> inputSnapshot,
		Map<String, Object> outputData, Map<String, Object> errorInfo, Instant startedAt, Instant completedAt) {
}
