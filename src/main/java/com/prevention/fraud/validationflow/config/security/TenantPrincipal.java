package com.prevention.fraud.validationflow.config.security;

/** Chamador autenticado; o tenant sempre vem da credencial, nunca do corpo da requisição. {@code subject} identifica a API key na auditoria. */
public record TenantPrincipal(String tenantId, String subject) {
}
