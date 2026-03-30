package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LocationRepository extends JpaRepository<Location, UUID> {
    Optional<Location> findByLocationName(String name);
    List<Location>     findByRegion(String region);
    List<Location>     findByStatus(Location.LocationStatus status);
    boolean            existsByLocationName(String name);
}
