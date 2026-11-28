package com.prevention.fraud.validationflow.application.provider;

import java.util.function.LongSupplier;

/** Porta para os eventos de provider assíncrono que vale contar; implementada fora de application. */
public interface ProviderMetrics {

	ProviderMetrics NONE = new ProviderMetrics() {
		public void callback(String provider, String outcome) { }
		public void poll(String provider, String outcome) { }
		public void cache(String provider, String result) { }
		public void gauges(LongSupplier pending, LongSupplier dead) { }
	};

	void callback(String provider, String outcome);

	void poll(String provider, String outcome);

	/** Resultado da consulta ao cache: hit, miss, expired, bypass ou stale_fallback. */
	void cache(String provider, String result);

	/** Registra os gauges de chamadas PENDING e DEAD (todos os tenants), lidos sob demanda. */
	void gauges(LongSupplier pending, LongSupplier dead);

}
