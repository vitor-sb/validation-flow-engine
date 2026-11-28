package com.prevention.fraud.validationflow.application.masking;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Mascara valores sensíveis. {@link #mask} é a política de log (documentos + credenciais); {@link #maskSecrets} é a
 * política de persistência (só credenciais: CPF/CNPJ ficam intactos no registro de auditoria).
 */
public final class LogMasker {

	private static final String SECRETS = "token|password|secret|authorization|api[-_]?key";

	private static final Pattern SENSITIVE = Pattern.compile("(?i).*(document|cpf|cnpj|" + SECRETS + ").*");

	private static final Pattern CREDENTIAL = Pattern.compile("(?i).*(" + SECRETS + ").*");

	private LogMasker() {
	}

	public static Object mask(Object value) {
		return mask(value, SENSITIVE);
	}

	/** Só credenciais; seguro para persistir na auditoria. */
	public static Object maskSecrets(Object value) {
		return mask(value, CREDENTIAL);
	}

	private static Object mask(Object value, Pattern sensitive) {
		if (value instanceof Map<?, ?> m) {
			Map<String, Object> out = new LinkedHashMap<>();
			m.forEach((k, v) -> out.put(String.valueOf(k), sensitive.matcher(String.valueOf(k)).matches() ? "***" : mask(v, sensitive)));
			return out;
		}
		if (value instanceof List<?> l) {
			return l.stream().map(e -> mask(e, sensitive)).toList();
		}
		return value;
	}

	public static boolean isCredential(String key) {
		return CREDENTIAL.matcher(key).matches();
	}

	/** Valores escalares literais guardados em chaves de credencial (inclusive aninhadas); valores vazios são ignorados. */
	public static Set<String> credentialValues(Object value) {
		Set<String> out = new LinkedHashSet<>();
		collect(value, false, out);
		return out;
	}

	private static void collect(Object v, boolean underCredential, Set<String> out) {
		if (v instanceof Map<?, ?> m) {
			m.forEach((k, e) -> collect(e, underCredential || isCredential(String.valueOf(k)), out));
		}
		else if (v instanceof Iterable<?> it) {
			it.forEach(e -> collect(e, underCredential, out));
		}
		else if (underCredential && v != null && !String.valueOf(v).isEmpty()) {
			out.add(String.valueOf(v));
		}
	}

	/** Troca exata (sem regex) de cada segredo conhecido por {@code ***} em todas as strings de {@code value}. */
	public static Object redact(Object value, Collection<String> secrets) {
		if (value instanceof String s) {
			String r = s;
			for (String secret : secrets.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
				r = r.replace(secret, "***");
			}
			return r;
		}
		if (value instanceof Map<?, ?> m) {
			Map<String, Object> out = new LinkedHashMap<>();
			m.forEach((k, v) -> out.put(String.valueOf(k), redact(v, secrets)));
			return out;
		}
		if (value instanceof List<?> l) {
			return l.stream().map(e -> redact(e, secrets)).toList();
		}
		return value;
	}

	/** Visão de persistência de {@code m}: valores de credencial mascarados; nulo continua nulo. */
	public static Map<String, Object> secrets(Map<String, Object> m) {
		return m == null ? null : asMap(maskSecrets(m));
	}

	/** Troca por {@code ***} os valores de credencial encontrados em {@code ctx}, em todas as strings de {@code value}. */
	public static Object redact(Object value, Map<String, Object> ctx) {
		return value == null ? null : redact(value, credentialValues(ctx));
	}

	/** {@code observed} espelha a árvore de condições (uma lista para AND/OR/NOT); campos de credencial nunca são registrados. */
	public static Object maskObserved(Map<String, Object> cond, Object observed) {
		if (observed instanceof List<?> obs && cond.get("conditions") instanceof List<?> subs) {
			List<Object> out = new ArrayList<>();
			for (int i = 0; i < obs.size(); i++) {
				out.add(maskObserved(asMap(subs.get(i)), obs.get(i)));
			}
			return out;
		}
		return isCredential(String.valueOf(cond.get("field"))) ? "***" : observed;
	}

	private static Map<String, Object> asMap(Object o) {
		Map<String, Object> out = new LinkedHashMap<>();
		if (o instanceof Map<?, ?> m) {
			m.forEach((k, v) -> out.put(String.valueOf(k), v));
		}
		return out;
	}

}
