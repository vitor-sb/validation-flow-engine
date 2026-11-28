package com.prevention.fraud.validationflow.application.provider;

import java.util.Map;

/**
 * Porta para uma fonte externa de dados (um registro público, um bureau pago). Só busca e normaliza dados; decidir
 * se os dados passam é papel do validator que a envolve, então os providers são trocáveis.
 *
 * <p>Timeout e retry são do engine ({@code ValidatorRunner}), não das implementações: reporte falhas com
 * {@link ProviderException} e ajuste {@code retryable}, mas não faça retry internamente. As implementações ainda
 * devem usar timeouts reais de conexão/leitura, senão uma tentativa cancelada mantém a thread presa.
 */
public interface DataProvider {

	String key();

	/** Devolve dados normalizados. Guarde só os campos necessários para decisões: o resultado é persistido na saída do nó. */
	/** {@code config} é a linha habilitada do tenant para este provider; colunas nulas significam os padrões do adapter. */
	Map<String, Object> fetch(ProviderConfig config, Map<String, Object> params);

	/** Parâmetros como identificam uma entrada de cache, para que valores equivalentes (ex.: documento formatado e sem máscara) compartilhem uma só. Roda antes de aplicar {@code keyFields}. */
	default Map<String, Object> cacheKeyParams(Map<String, Object> params) {
		return params;
	}

	/** Inicia uma chamada. Providers síncronos mantêm o padrão; os assíncronos devolvem {@link ProviderResult.Pending}. */
	default ProviderResult start(ProviderConfig config, Map<String, Object> params) {
		return new ProviderResult.Done(fetch(config, params));
	}

	/**
	 * Inicia uma chamada cuja resposta pode voltar por callback: {@code callback} traz o id e o token em claro que o provider
	 * deve enviar de volta. Providers com suporte a callback sobrescrevem; o padrão ignora o handle.
	 */
	default ProviderResult start(ProviderConfig config, Map<String, Object> params, CallbackHandle callback) {
		return start(config, params);
	}

	/** Normaliza o corpo de um callback para o mesmo formato canônico de {@link #fetch}; lança {@link ProviderException} se for inutilizável. */
	default Map<String, Object> normalizeCallback(ProviderConfig config, Map<String, Object> body) {
		throw new UnsupportedOperationException(key() + " does not accept callbacks");
	}

	/** Consulta uma chamada pendente. Só providers assíncronos implementam. */
	default ProviderResult poll(ProviderConfig config, String externalRef) {
		throw new UnsupportedOperationException(key() + " is not asynchronous");
	}

}
