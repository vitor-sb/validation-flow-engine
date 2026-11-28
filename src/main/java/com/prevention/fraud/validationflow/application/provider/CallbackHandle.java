package com.prevention.fraud.validationflow.application.provider;

import java.util.UUID;

/** O que o provider precisa para chamar de volta: o id da chamada e o token em claro (o engine guarda só o hash). */
public record CallbackHandle(UUID callId, String token) {
}
