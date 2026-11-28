package com.prevention.fraud.validationflow.adapter.out.postgres.repository;

import com.prevention.fraud.validationflow.adapter.out.postgres.entity.NodeExecutionEntity;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Toda consulta é filtrada por tenantId. */
public interface NodeExecutionJpaRepository extends JpaRepository<NodeExecutionEntity, UUID> {

	List<NodeExecutionEntity> findByTenantIdAndExecutionIdOrderByStartedAtAscCompletedAtAscAttemptAsc(String tenantId,
			UUID executionId);

}
