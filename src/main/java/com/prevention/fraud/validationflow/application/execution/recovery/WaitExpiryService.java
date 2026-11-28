package com.prevention.fraud.validationflow.application.execution.recovery;

import java.time.Clock;

import com.prevention.fraud.validationflow.application.execution.WaitCascade;
import java.util.LinkedHashMap;
import java.util.Map;

import com.prevention.fraud.validationflow.application.execution.ports.ExecutionMetrics;
import com.prevention.fraud.validationflow.application.execution.ports.ExecutionRepository;
import com.prevention.fraud.validationflow.domain.execution.FlowExecution;

/** Move execuções WAITING que passaram do prazo para TIMED_OUT. Vale para todos os tenants; cada linha é tratada sob o próprio tenant. */
public class WaitExpiryService {

	private final ExecutionRepository repository;

	private final Clock clock;

	private final WaitCascade cascade;

	private final ExecutionMetrics metrics;

	public WaitExpiryService(ExecutionRepository repository, Clock clock, ExecutionMetrics metrics) {
		this.metrics = metrics;
		this.repository = repository;
		this.clock = clock;
		this.cascade = new WaitCascade(repository);
	}

	private static Map<String, Object> waitExpired() {
		Map<String, Object> error = new LinkedHashMap<>();
		error.put("code", "WAIT_EXPIRED");
		error.put("retryable", false);
		error.put("message", "wait deadline expired");
		return error;
	}

	/** Devolve quantas execuções foram expiradas diretamente (as expiradas em cascata entram só na métrica). */
	public int expire() {
		int expired = 0;
		for (FlowExecution ex : repository.findWaitingExpiredBefore(clock.instant())) {
			FlowExecution timedOut = ex.timeOut(waitExpired());
			// lock otimista: ignorada se uma retomada, cancelamento ou cascata ganhou a corrida
			if (repository.update(timedOut)) {
				repository.audit(ex.tenantId(), ex.id(), "EXECUTION_WAIT_EXPIRED", ex.waitingNodeId(),
						Map.of("deadline", ex.waitDeadline().toString()));
				metrics.waitExpired();
				cascade.propagate(timedOut, "EXECUTION_WAIT_EXPIRED", (n, up) -> n.timeOut(waitExpired()),
						metrics::waitExpired);
				expired++;
			}
		}
		return expired;
	}

}
