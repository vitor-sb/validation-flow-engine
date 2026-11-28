package com.prevention.fraud.validationflow.application.execution.recovery;

import com.prevention.fraud.validationflow.application.execution.ports.ExecutionRepository;
import com.prevention.fraud.validationflow.application.execution.ports.IdempotencyRepository;
import com.prevention.fraud.validationflow.application.execution.WaitCascade;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import com.prevention.fraud.validationflow.domain.execution.FlowExecution;

/** Finaliza execuções abandonadas em RUNNING (ex.: queda da JVM). Vale para todos os tenants; cada linha é tratada sob o próprio tenant. */
public class RecoveryService {

	private final ExecutionRepository repository;

	private final IdempotencyRepository idempotency;

	private final Duration staleAfter;

	private final WaitCascade cascade;

	public RecoveryService(ExecutionRepository repository, IdempotencyRepository idempotency, Duration staleAfter) {
		this.repository = repository;
		this.idempotency = idempotency;
		this.staleAfter = staleAfter;
		this.cascade = new WaitCascade(repository);
	}

	/** Devolve quantas execuções foram marcadas como FAILED. */
	public int recover() {
		int failed = 0;
		for (FlowExecution ex : repository.findRunningStartedBefore(Instant.now().minus(staleAfter))) {
			FlowExecution f = ex.fail(ex.contextData(), "EXECUTION_ABANDONED", "execution abandoned while RUNNING");
			// lock otimista: ignorada se a execução terminou (ou mudou) desde que foi lida
			if (repository.update(f)) {
				repository.audit(ex.tenantId(), ex.id(), "EXECUTION_ABANDONED", null,
						Map.of("staleAfter", staleAfter.toString()));
				// um pai parado neste sub-flow esperaria para sempre por um filho que não existe mais
				cascade.propagate(f, "EXECUTION_CANCELLED", (n, up) -> n.cancel("CHILD_ABANDONED"), () -> { });
				failed++;
			}
		}
		idempotency.deleteExpiredOrphanIdempotency();
		return failed;
	}

}
