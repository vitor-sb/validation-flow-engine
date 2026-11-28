package com.prevention.fraud.validationflow.application.provider;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta; toda operação é filtrada por tenant. */
public interface ProviderCallRepository {

	/** Cria ou substitui a linha. */
	void save(ProviderCall call);

	/** Consulta do callback: o chamador ainda não tem tenant, quem o autentica é o token da própria chamada. */
	Optional<ProviderCall> findById(UUID id);

	Optional<ProviderCall> find(String tenantId, UUID id);

	/**
	 * Polling: devolve até {@code limit} chamadas POLL PENDING vencidas em {@code now} (de qualquer tenant) e empurra o
	 * {@code nextPollAt} delas para {@code leaseUntil} na mesma transação, com FOR UPDATE SKIP LOCKED. Assim, instâncias
	 * concorrentes nunca pegam a mesma chamada, e as de uma instância que caiu voltam após o lease.
	 */
	List<ProviderCall> claimDuePolls(Instant now, Instant leaseUntil, int limit);

	/**
	 * Dead letter: move para DEAD, com um motivo, as chamadas FAILED e as PENDING cuja execução não está mais WAITING
	 * (expirada, cancelada, encerrada), limpando {@code nextPollAt}. Devolve quantas linhas mudaram.
	 */
	int sweepDead(Instant now);

	List<ProviderCall> listByStatus(String tenantId, ProviderCall.Status status, int page, int size);

	long countByStatus(String tenantId, ProviderCall.Status status);

	/** Todos os tenants; alimenta os gauges operacionais. */
	long countByStatus(ProviderCall.Status status);

}
