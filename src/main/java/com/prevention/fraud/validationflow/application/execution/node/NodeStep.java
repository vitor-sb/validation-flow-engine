package com.prevention.fraud.validationflow.application.execution.node;

import com.prevention.fraud.validationflow.application.execution.ExecutionService;
import com.prevention.fraud.validationflow.domain.execution.FlowExecution;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** O que um handler enxerga da execução: o nó, o contexto compartilhado e o executor que registra e persiste. */
public record NodeStep(FlowExecution ex, String nodeId, String type, NodeConfig config, Map<String, Object> ctx,
		Map<String, Object> outputs, List<String> chain, ExecutionService host) {

	public FlowExecution fail(String code, String message) {
		return host.save(ex.fail(ctx, code, message));
	}

	/** Pausa a execução em WAITING neste nó (entrada de histórico PENDING) e a devolve; retorne-a de {@link NodeHandler#handle}. */
	public FlowExecution pause(String reason, Instant deadline) {
		return pause(reason, deadline, Map.of());
	}

	/** Igual a {@link #pause(String, Instant)}, com {@code details} gravado como saída da entrada PENDING do histórico. */
	public FlowExecution pause(String reason, Instant deadline, Map<String, Object> details) {
		host.recorder().recordNode(ex, nodeId, type, 1, "PENDING", details, null, ctx, Instant.now());
		return host.save(ex.waitAt(nodeId, deadline, reason, ctx));
	}

}
