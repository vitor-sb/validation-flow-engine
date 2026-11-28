package com.prevention.fraud.validationflow.application.execution;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import com.prevention.fraud.validationflow.application.flow.FlowException;
import com.prevention.fraud.validationflow.application.provider.ProviderCall;
import com.prevention.fraud.validationflow.application.provider.ProviderCallRepository;
import com.prevention.fraud.validationflow.application.provider.ProviderResult;
import com.prevention.fraud.validationflow.domain.execution.ExecutionStatus;

/** Tratamento de dead letter: move chamadas não concluídas para DEAD e deixa um operador recolocar uma em PENDING. */
public class ProviderCallAdminService {

	private final ProviderCallRepository calls;
	private final ExecutionService executions;
	private final Clock clock;

	public ProviderCallAdminService(ProviderCallRepository calls, ExecutionService executions, Clock clock) {
		this.calls = calls;
		this.executions = executions;
		this.clock = clock;
	}

	/** Chamadas FAILED e chamadas PENDING de execuções que expiraram, foram canceladas ou terminaram viram DEAD. */
	public int sweep() {
		return calls.sweepDead(clock.instant());
	}

	public List<ProviderCall> list(String tenantId, ProviderCall.Status status, int page, int size) {
		return calls.listByStatus(tenantId, status, page, size);
	}

	public long count(String tenantId, ProviderCall.Status status) {
		return calls.countByStatus(tenantId, status);
	}

	/** DEAD -> PENDING com as tentativas zeradas; 404 se a chamada não é do tenant, 409 a menos que esteja DEAD e a execução ainda em WAITING no nó. */
	public ProviderCall retry(String tenantId, UUID id) {
		var call = calls.find(tenantId, id).orElseThrow(FlowException::callNotFound);
		if (call.status() != ProviderCall.Status.DEAD) {
			throw FlowException.conflict("call is " + call.status() + "; only DEAD calls can be retried");
		}
		var ex = executions.get(tenantId, call.executionId());
		if (ex.status() != ExecutionStatus.WAITING || !call.nodeId().equals(ex.waitingNodeId())) {
			throw FlowException.conflict("execution is no longer waiting for this call (status " + ex.status() + ")");
		}
		var now = clock.instant();
		var again = call.withState(ProviderCall.Status.PENDING, 0,
				call.mode() == ProviderResult.Mode.POLL ? now : null, now);
		calls.save(again);
		return again;
	}

}
