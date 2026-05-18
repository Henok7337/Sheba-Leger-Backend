package com.shebaledger.core.repository;

import com.shebaledger.core.entity.RegionalDistributionSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegionalDistributionSnapshotRepository extends JpaRepository<RegionalDistributionSnapshot, String> {
    Optional<RegionalDistributionSnapshot> findByRegionIgnoreCase(String region);

    List<RegionalDistributionSnapshot> findAllByOrderByTotalCapitalDescRegionAsc();
}