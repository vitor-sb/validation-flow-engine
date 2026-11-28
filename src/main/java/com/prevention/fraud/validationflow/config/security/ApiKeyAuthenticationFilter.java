package com.prevention.fraud.validationflow.config.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Converte o {@code X-API-Key} em um {@link TenantPrincipal} com uma autoridade {@code SCOPE_*} por escopo. */
class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

	static final String HEADER = "X-API-Key";

	private final ApiKeyProperties properties;

	ApiKeyAuthenticationFilter(ApiKeyProperties properties) {
		this.properties = properties;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String key = request.getHeader(HEADER);
		if (key != null && !key.isEmpty()) {
			// ponytail: busca linear nas chaves configuradas; indexe por hash da chave se a lista crescer.
			// Chaves configuradas em branco nunca casam; MessageDigest.isEqual compara em tempo constante.
			byte[] given = key.getBytes(StandardCharsets.UTF_8);
			properties.apiKeys().stream().filter(k -> k.key() != null && !k.key().isEmpty()
					&& MessageDigest.isEqual(given, k.key().getBytes(StandardCharsets.UTF_8))).findFirst().ifPresent(k -> {
				List<SimpleGrantedAuthority> scopes = k.scopes() == null ? List.of()
						: k.scopes().stream().map(s -> new SimpleGrantedAuthority("SCOPE_" + s)).toList();
				SecurityContextHolder.getContext().setAuthentication(
						UsernamePasswordAuthenticationToken.authenticated(new TenantPrincipal(k.tenantId(), k.name() != null ? k.name() : k.tenantId()), null, scopes));
			});
		}
		chain.doFilter(request, response);
	}

}
