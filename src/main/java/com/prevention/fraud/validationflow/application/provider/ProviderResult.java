package com.prevention.fraud.validationflow.application.provider;

import java.time.Duration;
import java.util.Map;

/** Resultado de {@link DataProvider#start} / {@link DataProvider#poll}: os dados agora, ou uma chamada ainda em andamento. */
public sealed interface ProviderResult {

	enum Mode { CALLBACK, POLL }

	/** Dados normalizados, no mesmo formato canônico de {@link DataProvider#fetch}. */
	record Done(Map<String, Object> data) implements ProviderResult {
	}

	/** {@code externalRef} é o id da chamada no provider; {@code pollAfter} é o primeiro intervalo de polling (modo POLL). */
	record Pending(String externalRef, Mode mode, Duration pollAfter) implements ProviderResult {
	}

}
