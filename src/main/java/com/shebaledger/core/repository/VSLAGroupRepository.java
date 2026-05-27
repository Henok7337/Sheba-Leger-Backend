package com.shebaledger.core.repository;

import com.shebaledger.core.entity.VSLAGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VSLAGroupRepository extends JpaRepository<VSLAGroup, UUID> {
    Optional<VSLAGroup> findByGroupName(String groupName);
    List<VSLAGroup>     findByStatus(VSLAGroup.GroupStatus status);
    long                countByStatus(VSLAGroup.GroupStatus status);

    @Query("SELECT g FROM VSLAGroup g WHERE g.location.id = :locationId")
    List<VSLAGroup> findByLocationId(@Param("locationId") UUID locationId);

    @Query("SELECT g FROM VSLAGroup g LEFT JOIN FETCH g.location")
    List<VSLAGroup> findAllWithLocation();

    @Query("SELECT g FROM VSLAGroup g WHERE g.location.tenantId = :tenantId")
    List<VSLAGroup> findByLocationTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT g FROM VSLAGroup g WHERE g.location.id = :locationId AND g.location.tenantId = :tenantId")
    List<VSLAGroup> findByLocationIdAndTenantId(@Param("locationId") UUID locationId,
                                                @Param("tenantId") UUID tenantId);

    @Query("SELECT SUM(g.totalCapital) FROM VSLAGroup g")
    BigDecimal sumTotalCapitalAll();

    @Query("SELECT SUM(g.totalCapital) FROM VSLAGroup g WHERE g.status = 'ACTIVE'")
    BigDecimal sumTotalCapitalActive();
}
