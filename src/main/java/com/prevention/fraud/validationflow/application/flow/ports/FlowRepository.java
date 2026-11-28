package com.prevention.fraud.validationflow.application.flow.ports;

import java.util.Optional;
import java.util.UUID;

import com.prevention.fraud.validationflow.domain.flow.FlowDefinition;
import com.prevention.fraud.validationflow.domain.flow.FlowStatus;

import java.util.List;

/** Porta; toda operação é filtrada pelo tenant presente na definição ou no argumento. */
public interface FlowRepository {

	record Page<T>(List<T> items, long total) {
	}

	/** Próxima versão da chave dentro do tenant (1 se ainda não existir nenhuma). */
	int nextVersion(String tenantId, String flowKey);

	/** Uma página de flows do tenant (mais novos primeiro); filtros nulos são ignorados. */
	Page<FlowDefinition> list(String tenantId, String flowKey, FlowStatus status, String userType, String context,
			int page, int size);

	/** Versões ACTIVE do tenant que casam com o flowKey (se não nulo) ou, senão, com (userType, context); devolve no máximo 2 para o chamador detectar ambiguidade. */
	List<FlowDefinition> findActive(String tenantId, String flowKey, String userType, String context);

	FlowDefinition save(FlowDefinition flow);

	Optional<FlowDefinition> findById(String tenantId, UUID id);

	/** Reescreve um DRAFT no lugar; false quando o flow não é um DRAFT desse tenant. */
	boolean updateDraft(FlowDefinition flow);

	/**
	 * Em uma transação, arquiva a versão ACTIVE do tenant com o mesmo (userType, context) e ativa
	 * este DRAFT. False quando o flow já não é DRAFT; uma ativação concorrente do mesmo seletor
	 * aparece como DataIntegrityViolationException.
	 */
	boolean activate(String tenantId, UUID id);

	/** Arquiva um flow não arquivado; false se não for encontrado ou já estiver arquivado. */
	boolean archive(String tenantId, UUID id);

}
