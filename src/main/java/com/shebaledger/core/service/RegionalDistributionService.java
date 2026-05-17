package com.shebaledger.core.service;

import com.shebaledger.core.dto.response.RegionalDistributionResponse;
import com.shebaledger.core.entity.RegionalDistributionSnapshot;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.repository.RegionalDistributionSnapshotRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RegionalDistributionService {
    private static final String UNASSIGNED_REGION = "UNASSIGNED";

    private final VSLAGroupRepository groupRepo;
    private final RegionalDistributionSnapshotRepository snapshotRepo;

    public RegionalDistributionService(VSLAGroupRepository groupRepo,
                                       RegionalDistributionSnapshotRepository snapshotRepo) {
        this.groupRepo = groupRepo;
        this.snapshotRepo = snapshotRepo;
    }

    @PostConstruct
    @Transactional
    public void initializeSnapshots() {
        refreshAllSnapshots();
    }

    @Scheduled(cron = "${regional.distribution.refresh-cron:0 */30 * * * *}")
    @Transactional
    public void refreshScheduledSnapshots() {
        refreshAllSnapshots();
    }

    @Transactional
    public void refreshAllSnapshots() {
        List<VSLAGroup> groups = groupRepo.findAllWithLocation();
        Map<String, List<VSLAGroup>> groupsByRegion = groups.stream()
                .collect(Collectors.groupingBy(this::resolveRegionName, LinkedHashMap::new, Collectors.toList()));

        BigDecimal overallCapital = groups.stream()
                .map(group -> safeCapital(group.getTotalCapital()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<RegionalDistributionSnapshot> snapshots = groupsByRegion.entrySet().stream()
                .map(entry -> {
                    BigDecimal regionCapital = entry.getValue().stream()
                            .map(group -> safeCapital(group.getTotalCapital()))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal percentage = overallCapital.signum() == 0
                            ? BigDecimal.ZERO
                            : regionCapital.multiply(BigDecimal.valueOf(100)).divide(overallCapital, 2, RoundingMode.HALF_UP);
                    return RegionalDistributionSnapshot.builder()
                            .region(entry.getKey())
                            .groupCount(entry.getValue().size())
                            .totalCapital(regionCapital)
                            .totalCapitalPercentage(percentage)
                            .build();
                })
                .sorted(Comparator.comparing(RegionalDistributionSnapshot::getTotalCapital, Comparator.reverseOrder())
                        .thenComparing(RegionalDistributionSnapshot::getRegion, String.CASE_INSENSITIVE_ORDER))
                .toList();

        snapshotRepo.deleteAllInBatch();
        snapshotRepo.saveAll(snapshots);
    }

    @Transactional(readOnly = true)
    public List<RegionalDistributionResponse> getRegionalDistribution(String region) {
        String normalizedRegion = normalize(region);
        if (normalizedRegion != null && normalizedRegion.isBlank()) {
            throw new IllegalArgumentException("region must not be blank");
        }

        List<RegionalDistributionSnapshot> snapshots = normalizedRegion == null
                ? snapshotRepo.findAllByOrderByTotalCapitalDescRegionAsc()
                : snapshotRepo.findByRegionIgnoreCase(normalizedRegion).stream().toList();

        if (snapshots.isEmpty() && normalizedRegion == null) {
            refreshAllSnapshots();
            snapshots = snapshotRepo.findAllByOrderByTotalCapitalDescRegionAsc();
        }

        return snapshots.stream()
                .map(snapshot -> new RegionalDistributionResponse(
                        snapshot.getRegion(),
                        snapshot.getGroupCount(),
                        snapshot.getTotalCapital(),
                        snapshot.getTotalCapitalPercentage()))
                .toList();
    }

    @Transactional
    public void refreshAfterGroupChange() {
        refreshAllSnapshots();
    }

    @Transactional
    public void refreshAfterLocationChange() {
        refreshAllSnapshots();
    }

    private String resolveRegionName(VSLAGroup group) {
        if (group.getLocation() == null || group.getLocation().getRegion() == null || group.getLocation().getRegion().isBlank()) {
            return UNASSIGNED_REGION;
        }
        return group.getLocation().getRegion().trim();
    }

    private BigDecimal safeCapital(BigDecimal capital) {
        return capital != null ? capital : BigDecimal.ZERO;
    }

    private String normalize(String region) {
        return region != null ? region.trim() : null;
    }
}