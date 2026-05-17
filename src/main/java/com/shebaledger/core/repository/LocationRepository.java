package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LocationRepository extends JpaRepository<Location, UUID> {
    List<Location> findByTenantId(UUID tenantId);
    List<Location> findByTenantIdAndRegion(UUID tenantId, String region);
    List<Location> findByTenantIdAndStatus(UUID tenantId, Location.LocationStatus status);
    List<Location> findByRegion(String region);
    List<Location> findByStatus(Location.LocationStatus status);
    boolean existsByTenantIdAndRegionAndSubcityAndWoredaAndKebele(UUID tenantId, String region, String subcity, String woreda, String kebele);
}
