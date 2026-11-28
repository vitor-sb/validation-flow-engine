package com.prevention.fraud.validationflow.application.execution.node;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Visões tipadas das árvores JSON sem tipo (snapshot, contexto): copiam os dados em vez de fazer cast sem checagem. */
public final class Maps {

	private Maps() {
	}

	/** Cópia de {@code o} como mapa com chave String; vazio quando {@code o} não é um mapa. */
	public static Map<String, Object> of(Object o) {
		Map<String, Object> out = new LinkedHashMap<>();
		if (o instanceof Map<?, ?> m) {
			m.forEach((k, v) -> out.put(String.valueOf(k), v));
		}
		return out;
	}

	/** Cópia de {@code o} como lista de mapas; vazia quando {@code o} não é uma lista. */
	public static List<Map<String, Object>> list(Object o) {
		List<Map<String, Object>> out = new ArrayList<>();
		if (o instanceof List<?> l) {
			l.forEach(e -> out.add(of(e)));
		}
		return out;
	}

	/** Cópia de {@code o} como mapa String -> String (valores convertidos para texto); vazio quando {@code o} não é um mapa. */
	public static Map<String, String> strings(Object o) {
		Map<String, String> out = new LinkedHashMap<>();
		of(o).forEach((k, v) -> out.put(k, String.valueOf(v)));
		return out;
	}

}
