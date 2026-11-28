package com.prevention.fraud.validationflow.application.validator;

import java.util.Map;
import java.util.Set;

/**
 * Uma etapa de validação plugável, descoberta como bean do Spring e identificada por sua {@link #key()} estável.
 *
 * <p>As implementações DEVEM ser idempotentes: o engine pode executá-las de novo após um timeout ou falha retentável.
 * No timeout, a tarefa em andamento é cancelada com {@code Future.cancel(true)} antes do retry,
 * então as implementações devem reagir à interrupção da thread e parar logo.
 *
 * <p>As mensagens de {@link ValidatorException} são persistidas e logadas como estão: NÃO PODEM conter credenciais nem
 * dados de entrada. Mensagens de outras exceções nunca são persistidas.
 */
public interface ValidatorStrategy {

	record ValidationInput(Map<String, Object> data, Map<String, Object> config, String tenantId) {

		public ValidationInput(Map<String, Object> data, Map<String, Object> config) {
			this(data, config, null);
		}

	}

	record ValidationResult(boolean success, Map<String, Object> output) {
	}

	String key();

	ValidationResult execute(ValidationInput input);

	/** Descreve o {@code config} do validator (schema livre). */
	default Map<String, Object> schema() {
		return Map.of();
	}

	/** Chave do {@code DataProvider} por trás deste validator (igual a {@code provider_config.provider_key}); nulo se não houver. */
	default String providerKey() {
		return null;
	}

	default Set<String> capabilities() {
		return Set.of();
	}

	/** Último recurso quando uma falha retentável esgotou as tentativas: um resultado para usar no lugar, ou vazio para falhar. */
	default java.util.Optional<ValidationResult> fallback(ValidationInput input, String errorCode) {
		return java.util.Optional.empty();
	}

}
