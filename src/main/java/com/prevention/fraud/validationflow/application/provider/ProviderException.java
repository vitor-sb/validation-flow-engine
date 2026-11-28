package com.prevention.fraud.validationflow.application.provider;

/**
 * Falha de um provider externo. A mensagem é persistida e logada como está, então NÃO PODE conter credenciais,
 * parâmetros da requisição nem corpos de resposta.
 */
public class ProviderException extends RuntimeException {

	private final String code;

	private final boolean retryable;

	public ProviderException(String code, String message, boolean retryable) {
		super(message);
		this.code = code;
		this.retryable = retryable;
	}

	public ProviderException(String code, String message, boolean retryable, Throwable cause) {
		super(message, cause);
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
