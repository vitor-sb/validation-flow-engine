package com.prevention.fraud.validationflow.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import com.prevention.fraud.validationflow.application.execution.ports.ExecutionRepository;
import com.prevention.fraud.validationflow.application.execution.ports.IdempotencyRepository;
import com.prevention.fraud.validationflow.application.execution.recovery.RecoveryService;

/** Desligado, a menos que {@code app.recovery.stale-after} esteja definido; deve ser maior que a execução mais longa possível. */
@Configuration
@EnableScheduling
@ConditionalOnProperty("app.recovery.stale-after")
class RecoveryConfig {

	private final RecoveryService service;

	RecoveryConfig(ExecutionRepository repository, IdempotencyRepository idempotency, @Value("${app.recovery.stale-after}") Duration staleAfter) {
		this.service = new RecoveryService(repository, idempotency, staleAfter);
	}

	@Scheduled(fixedDelayString = "${app.recovery.interval:PT1M}")
	void run() {
		service.recover();
	}

}
