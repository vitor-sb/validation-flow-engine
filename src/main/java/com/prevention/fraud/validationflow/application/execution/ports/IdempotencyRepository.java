package com.prevention.fraud.validationflow.application.execution.ports;

import java.util.UUID;

/** Porta; toda operação por chave é filtrada por tenant. */
public interface IdempotencyRepository {

	/** Reserva (tenant, chave) de forma atômica; false se já estiver reservada. */
	boolean claimIdempotency(String tenantId, String key, String requestHash, java.time.Duration lease);

	/** A reserva como (requestHash, executionId ou nulo enquanto o vencedor ainda executa). */
	java.util.Optional<IdempotencyClaim> findIdempotency(String tenantId, String key);

	void completeIdempotency(String tenantId, String key, UUID executionId);

	/** Descarta uma reserva cuja execução nunca começou (ex.: entrada rejeitada), liberando a chave para reuso. */
	void releaseIdempotency(String tenantId, String key);

	/** Só para recovery: apaga reservas sem execução cujo lease venceu, em todos os tenants; devolve quantas. */
	int deleteExpiredOrphanIdempotency();

	/** Só para retenção: apaga reservas criadas antes do corte, em todos os tenants, exceto as reservas ativas (sem execução e lease ainda válido); devolve quantas. */
	int deleteIdempotencyCreatedBefore(java.time.Instant cutoff);

	record IdempotencyClaim(String requestHash, UUID executionId) {
	}

}
