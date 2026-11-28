package com.prevention.fraud.validationflow.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import com.prevention.fraud.validationflow.application.execution.ports.IdempotencyRepository;
import com.prevention.fraud.validationflow.application.execution.idempotency.IdempotencyRetentionService;

/** Desligado, a menos que {@code app.retention.idempotency} esteja definido: por quanto tempo o replay de uma Idempotency-Key é aceito. */
@Configuration
@EnableScheduling
@ConditionalOnProperty("app.retention.idempotency")
class RetentionConfig {

	private final IdempotencyRetentionService service;

	RetentionConfig(IdempotencyRepository repository, @Value("${app.retention.idempotency}") Duration retention) {
		this.service = new IdempotencyRetentionService(repository, retention);
	}

	@Scheduled(fixedDelayString = "${app.retention.interval:PT1H}")
	void run() {
		service.purge();
	}

}
