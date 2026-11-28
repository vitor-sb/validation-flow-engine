package com.prevention.fraud.validationflow.adapter.out.postgres.repository;

import com.prevention.fraud.validationflow.adapter.out.postgres.entity.IdempotencyKeyEntity;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** As consultas por chave são filtradas por tenantId; os dois deletes (varreduras) atravessam tenants de propósito (recovery, retenção). */
public interface IdempotencyKeyJpaRepository extends JpaRepository<IdempotencyKeyEntity, IdempotencyKeyEntity.Key> {

	/** Uma reserva órfã (sem execution_id e com lease vencido) é assumida de forma atômica; o lock da linha garante um único vencedor. */
	@Modifying(clearAutomatically = true)
	@Query(nativeQuery = true, value = """
			INSERT INTO idempotency_key (tenant_id, idempotency_key, request_hash, locked_until)
			VALUES (:tenantId, :key, :requestHash, now() + make_interval(secs => :leaseSeconds))
			ON CONFLICT (tenant_id, idempotency_key) DO UPDATE SET request_hash = EXCLUDED.request_hash,
			  locked_until = EXCLUDED.locked_until, created_at = now()
			WHERE idempotency_key.execution_id IS NULL AND idempotency_key.locked_until < now()""")
	int claim(@Param("tenantId") String tenantId, @Param("key") String key, @Param("requestHash") String requestHash,
			@Param("leaseSeconds") double leaseSeconds);

	@Modifying(clearAutomatically = true)
	@Query("update IdempotencyKeyEntity k set k.executionId = :executionId "
			+ "where k.id.tenantId = :tenantId and k.id.idempotencyKey = :key")
	int complete(@Param("tenantId") String tenantId, @Param("key") String key,
			@Param("executionId") UUID executionId);

	@Modifying(clearAutomatically = true)
	@Query("delete from IdempotencyKeyEntity k "
			+ "where k.id.tenantId = :tenantId and k.id.idempotencyKey = :key and k.executionId is null")
	int release(@Param("tenantId") String tenantId, @Param("key") String key);

	@Modifying(clearAutomatically = true)
	@Query(nativeQuery = true,
			value = "DELETE FROM idempotency_key WHERE execution_id IS NULL AND locked_until < now()")
	int deleteExpiredOrphan();

	@Modifying(clearAutomatically = true)
	@Query(nativeQuery = true, value = """
			DELETE FROM idempotency_key WHERE created_at < :cutoff
			AND NOT (execution_id IS NULL AND locked_until > now())""")
	int deleteCreatedBefore(@Param("cutoff") Instant cutoff);

}
