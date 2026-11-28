package com.prevention.fraud.validationflow.application.execution.ports;

import java.util.Map;
import java.util.UUID;

import com.prevention.fraud.validationflow.domain.execution.FlowExecution;
import com.prevention.fraud.validationflow.domain.execution.NodeExecution;

/** Porta; toda operação é filtrada por tenant. */
public interface ExecutionRepository {

	/** Insere uma execução nova (lockVersion como informado). */
	void insert(FlowExecution execution);

	/** Persiste a mudança de estado se o lockVersion armazenado ainda for igual ao informado, incrementando-o; false caso contrário. */
	boolean update(FlowExecution execution);

	java.util.Optional<FlowExecution> findById(String tenantId, UUID id);

	void recordNode(String tenantId, UUID executionId, String nodeId, String nodeType, int attempt,
			String status, Map<String, Object> output, Map<String, Object> error, Map<String, Object> input,
			java.time.Instant startedAt);

	java.util.List<NodeExecution> findNodes(String tenantId, UUID executionId);

	/** Mais novas primeiro. */
	java.util.List<FlowExecution> list(String tenantId, int limit, long offset);

	long count(String tenantId);

	/** Só para métricas: execuções WAITING de TODOS os tenants. */
	long countWaiting();

	void audit(String tenantId, UUID executionId, String eventType, String nodeId, Map<String, Object> details);

	/** Só para recovery: execuções RUNNING de TODOS os tenants iniciadas antes do corte. */
	java.util.List<FlowExecution> findRunningStartedBefore(java.time.Instant cutoff);

	/** Execuções de sub-flow em WAITING iniciadas pelo pai informado. */
	java.util.List<FlowExecution> findWaitingChildren(String tenantId, UUID parentId);

	/** Só para o job de expiração: execuções WAITING de TODOS os tenants cujo wait_deadline é anterior ao instante informado. */
	java.util.List<FlowExecution> findWaitingExpiredBefore(java.time.Instant now);

}
