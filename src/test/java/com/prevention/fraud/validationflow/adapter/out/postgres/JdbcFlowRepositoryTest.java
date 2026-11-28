package com.prevention.fraud.validationflow.adapter.out.postgres;

import com.prevention.fraud.validationflow.domain.flow.FlowDefinition;
import com.prevention.fraud.validationflow.domain.flow.GraphValidator;
import java.util.List;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.prevention.fraud.validationflow.application.flow.FlowService;
import com.prevention.fraud.validationflow.domain.flow.FlowStatus;
import com.prevention.fraud.validationflow.domain.flow.InputField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers(disabledWithoutDocker = true)
class JdbcFlowRepositoryTest {

	@Container
	static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:16");

	@Test
	void tenantsCanCreateSameFlowKeyWithoutCollision() {
		Flyway.configure().dataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()).load().migrate();
		var repo = JpaTestContext.flowRepository(JpaTestContext.start(pg));
		var service = new FlowService(repo, new com.prevention.fraud.validationflow.domain.flow.GraphValidator(t -> false));
		var cmd = new FlowService.CreateFlow("kyc", "PF", "ONB", "KYC", null, Map.of("nodes", List.of()),
				List.of(new InputField("cpf", "STRING", true)), null);
		assertEquals(1, service.createDraft("a", "a", cmd).version());
		assertEquals(2, service.createDraft("a", "a", cmd).version());
		var b = service.createDraft("b", "b", cmd);
		assertEquals(1, b.version());
		assertEquals(FlowStatus.DRAFT, b.status());
		// isolamento entre tenants: o contador de versão do b ignora as linhas do a, e a linha do b não é afetada pelos creates do a
		assertEquals(3, repo.nextVersion("a", "kyc"));
		assertEquals(2, repo.nextVersion("b", "kyc"));
		// a violação de unicidade (tenant_id, flow_key, version) aparece como DataIntegrityViolationException (mapeada para 409)
		assertThrows(DataIntegrityViolationException.class, () -> repo.save(new com.prevention.fraud.validationflow.domain.flow.FlowDefinition(java.util.UUID.randomUUID(),
				b.tenantId(), b.flowKey(), b.version(), b.status(), b.userType(), b.context(), b.displayName(),
				b.description(), b.graphDefinition(), b.inputContract(), b.metadata(), b.createdBy(), b.createdAt())));
	}

}
