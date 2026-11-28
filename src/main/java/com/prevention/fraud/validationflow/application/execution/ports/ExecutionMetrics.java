package com.prevention.fraud.validationflow.application.execution.ports;

/** Porta para os eventos de execução que vale contar; implementada fora de application, que assim fica livre de bibliotecas de métricas. */
public interface ExecutionMetrics {

	void nodeTimeout(String validator);

	void nodeError(String validator, String code);

	void nodeRetry(String validator);

	void nodeRejected(String validator);

	void executionFinished(String status, java.time.Duration duration);

	void nodeFinished(String type, String status, java.time.Duration duration);

	void resumed();

	void cancelled();

	void waitExpired();

	/** Registra o gauge de execuções em WAITING, lido sob demanda do supplier informado. */
	void waitingGauge(java.util.function.LongSupplier waiting);

}
