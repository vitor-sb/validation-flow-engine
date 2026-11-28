package com.prevention.fraud.validationflow.application.validator;

/**
 * Lançada por um {@link ValidatorStrategy} para reportar falha; só as {@code retryable} sofrem retry. A mensagem é
 * persistida como está (error_info de node_execution/flow_execution) e logada, então NÃO PODE conter credenciais nem dados de entrada.
 */
public class ValidatorException extends RuntimeException {

	private final String code;

	private final boolean retryable;

	public ValidatorException(String code, String message, boolean retryable) {
		super(message);
		this.code = code;
		this.retryable = retryable;
	}

	public String code() {
		return code;
	}

	public boolean retryable() {
		return retryable;
	}

}
