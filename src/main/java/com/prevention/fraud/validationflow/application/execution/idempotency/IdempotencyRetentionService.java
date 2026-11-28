package com.prevention.fraud.validationflow.application.execution.idempotency;

import com.prevention.fraud.validationflow.application.execution.ports.IdempotencyRepository;
import java.time.Duration;
import java.time.Instant;

/** Remove chaves de idempotência antigas; um replay depois da janela de retenção executa o flow de novo. Vale para todos os tenants. */
public class IdempotencyRetentionService {

	private final IdempotencyRepository repository;

	private final Duration retention;

	public IdempotencyRetentionService(IdempotencyRepository repository, Duration retention) {
		this.repository = repository;
		this.retention = retention;
	}

	/** Devolve quantas chaves foram apagadas. */
	public int purge() {
		return repository.deleteIdempotencyCreatedBefore(Instant.now().minus(retention));
	}

}
