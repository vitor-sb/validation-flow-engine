package com.prevention.fraud.validationflow.adapter.out.postgres;

import com.prevention.fraud.validationflow.adapter.out.postgres.repository.JpaExecutionRepository;
import com.prevention.fraud.validationflow.adapter.out.postgres.repository.JpaFlowRepository;
import com.prevention.fraud.validationflow.adapter.out.postgres.repository.JpaIdempotencyRepository;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.prevention.fraud.validationflow.application.execution.ports.ExecutionRepository;
import com.prevention.fraud.validationflow.application.execution.ports.IdempotencyRepository;
import com.prevention.fraud.validationflow.application.flow.ports.FlowRepository;

import tools.jackson.databind.json.JsonMapper;

/** Contexto Spring mínimo, sem web (JPA + Flyway + adapter do postgres), para testes de repositório que montam os próprios objetos. */
final class JpaTestContext {

	@org.springframework.boot.test.context.TestConfiguration
	@EnableAutoConfiguration
	@Import({ JpaFlowRepository.class, JpaExecutionRepository.class, JpaIdempotencyRepository.class,
			com.prevention.fraud.validationflow.adapter.out.postgres.repository.JpaProviderConfigRepository.class,
			com.prevention.fraud.validationflow.adapter.out.postgres.repository.JpaProviderCallRepository.class,
			com.prevention.fraud.validationflow.adapter.out.postgres.repository.JpaProviderCacheRepository.class })
	static class Config {

		@org.springframework.context.annotation.Bean
		JsonMapper jsonMapper() {
			return JsonMapper.builder().build();
		}

	}

	private JpaTestContext() {
	}

	static ConfigurableApplicationContext start(PostgreSQLContainer pg) {
		return new SpringApplicationBuilder(Config.class).web(WebApplicationType.NONE)
				.properties("spring.datasource.url=" + pg.getJdbcUrl(), "spring.datasource.username=" + pg.getUsername(),
						"spring.datasource.password=" + pg.getPassword(), "spring.jpa.hibernate.ddl-auto=validate",
						"spring.jpa.open-in-view=false")
				.run();
	}

	static FlowRepository flowRepository(ConfigurableApplicationContext ctx) {
		return ctx.getBean(FlowRepository.class);
	}

	static ExecutionRepository executionRepository(ConfigurableApplicationContext ctx) {
		return ctx.getBean(ExecutionRepository.class);
	}

	static IdempotencyRepository idempotencyRepository(ConfigurableApplicationContext ctx) {
		return ctx.getBean(IdempotencyRepository.class);
	}

}
