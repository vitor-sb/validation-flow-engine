package com.prevention.fraud.validationflow.application.execution.node;

import com.prevention.fraud.validationflow.application.execution.ExecutionService;
import com.prevention.fraud.validationflow.application.flow.FlowException;
import com.prevention.fraud.validationflow.application.flow.FlowService;
import com.prevention.fraud.validationflow.domain.flow.ConditionEvaluator;
import com.prevention.fraud.validationflow.domain.execution.ExecutionStatus;
import com.prevention.fraud.validationflow.domain.execution.FlowExecution;
import com.prevention.fraud.validationflow.domain.flow.FlowDefinition;
import com.prevention.fraud.validationflow.domain.flow.GraphValidator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Executa o flow filho de um nó SUB_FLOW: checagem de ciclo/profundidade, mapeamento de entrada e de saída. */
public class SubFlowRunner {

	/** Executa um flow como filho; implementado por {@link ExecutionService}. */
	@FunctionalInterface
	public interface ChildRun {

		FlowExecution run(String tenantId, FlowDefinition flow, String correlationId, Map<String, Object> input,
				UUID parentId, String parentNodeId, List<String> chain, Map<String, Object> ctx);

	}

	/** Uma falha ({@code code} preenchido, com {@code details}), um {@code waitingChild} (pausado) ou o {@code output} mapeado. */
	public record Outcome(String code, String message, Map<String, Object> details, Map<String, Object> output,
			FlowExecution waitingChild) {
	}

	private final FlowService flows;

	public SubFlowRunner(FlowService flows) {
		this.flows = flows;
	}

	/**
	 * Executa o flow filho (versão ativa no momento) só com a entrada mapeada e traz de volta só a saída mapeada. Profundidade:
	 * o filho roda no nível {@code chain.size()} (raiz = 0) e não pode passar do maxDepth do nó (padrão
	 * {@link GraphValidator#MAX_SUB_FLOW_DEPTH}).
	 */
	public Outcome run(FlowExecution ex, String nodeId, NodeConfig config, Map<String, Object> ctx,
			List<String> chain, ChildRun childRun) {
		String childKey = config.flowKey();
		int limit = config.maxDepth() != null ? config.maxDepth() : GraphValidator.MAX_SUB_FLOW_DEPTH;
		String code;
		String message;
		Map<String, Object> details = new LinkedHashMap<>(Map.of("nodeId", nodeId));
		if (chain.contains(childKey)) {
			code = "SUB_FLOW_CYCLE_DETECTED";
			message = "sub-flow " + childKey + " is already running in this chain " + chain;
		}
		else if (chain.size() > limit) {
			code = "SUB_FLOW_DEPTH_EXCEEDED";
			message = "sub-flow " + childKey + " would run at depth " + chain.size() + ", maxDepth is " + limit;
		}
		else {
			code = null;
			message = null;
		}
		Map<String, Object> childCtx = new HashMap<>();
		FlowExecution child = null;
		if (code == null) {
			Map<String, Object> input = new LinkedHashMap<>();
			config.inputMapping().forEach((name, path) -> {
				Object v = ConditionEvaluator.lookup(ctx, jsonPath(path));
				if (v != null) {
					input.put(name, v);
				}
			});
			try {
				FlowDefinition flow = flows.resolveActive(ex.tenantId(), childKey, null, null);
				child = childRun.run(ex.tenantId(), flow, ex.correlationId(), input, ex.id(), nodeId, chain, childCtx);
			}
			catch (FlowException e) {
				code = e.kind() == FlowException.Kind.INVALID_INPUT ? "SUB_FLOW_INVALID_INPUT" : "SUB_FLOW_NOT_FOUND";
				message = String.valueOf(e.getMessage());
			}
			if (child != null && child.status() == ExecutionStatus.WAITING) {
				return new Outcome(null, null, details, null, child);
			}
			if (child != null && child.status() != ExecutionStatus.COMPLETED) {
				code = "SUB_FLOW_FAILED"; // onFailure é sempre FAIL_PARENT
				message = "sub-flow " + childKey + " ended " + child.status();
				details.put("childExecutionId", child.id().toString());
				details.put("childError", child.errorInfo() == null ? Map.of() : child.errorInfo());
			}
		}
		if (code != null) {
			return new Outcome(code, message, details, null, null);
		}
		Map<String, Object> out = new LinkedHashMap<>();
		config.outputMapping().forEach((name, path) -> {
			Object v = ConditionEvaluator.lookup(childCtx, jsonPath(path));
			if (v != null) {
				out.put(name, v);
			}
		});
		out.put("success", true);
		out.put("childExecutionId", child.id().toString());
		return new Outcome(null, null, details, out, null);
	}

	/** Só há suporte a JSONPath simples com pontos ({@code $.a.b}); {@code $} sozinho é o contexto inteiro. */
	private static String jsonPath(String path) {
		return path.startsWith("$.") ? path.substring(2) : path.substring(1);
	}

}
