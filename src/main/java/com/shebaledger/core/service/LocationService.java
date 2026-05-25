package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.CreateLocationRequest;
import com.shebaledger.core.dto.response.LocationResponse;
import com.shebaledger.core.entity.*;
import com.shebaledger.core.repository.*;
import com.shebaledger.core.security.IdentityServerClient;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocationService {

    private final LocationRepository locationRepo;
    private final VSLAGroupRepository groupRepo;
    private final AuditService auditService;
    private final IdentityServerClient identityServerClient;
    private final RegionalDistributionService regionalDistributionService;

    @Transactional
    public LocationResponse createLocation(CreateLocationRequest req, String actorId) {
        Map<String, Object> data = fetchTenantData(req.getTenantId());

        String region = extractString(data, "region");
        String subcity = extractString(data, "subcity");
        String woreda = extractString(data, "woreda");
        String kebele = extractString(data, "kebele");
        Integer maximumMembers = (Integer) data.get("maxMembers");
        BigDecimal interestRate = convertToBigDecimal(data.get("interestRate"));
        BigDecimal shareValue = convertToBigDecimal(data.get("shareValue"));

        if (region == null || region.isBlank()) {
            throw new IllegalArgumentException("Region is required on the tenant record");
        }

        String normalizedSubcity = subcity != null ? subcity : "";
        String normalizedWoreda = woreda != null ? woreda : "";
        String normalizedKebele = kebele != null ? kebele : "";

        if (locationRepo.existsByTenantIdAndRegionAndSubcityAndWoredaAndKebele(
                req.getTenantId(), region, normalizedSubcity, normalizedWoreda, normalizedKebele)) {
            throw new IllegalArgumentException(
                    "Location already exists for this tenant with the same region, subcity, woreda, and kebele");
        }

        Location loc = Location.builder()
                .tenantId(req.getTenantId())
                .region(region)
                .subcity(normalizedSubcity.isEmpty() ? null : normalizedSubcity)
                .woreda(normalizedWoreda.isEmpty() ? null : normalizedWoreda)
                .kebele(normalizedKebele.isEmpty() ? null : normalizedKebele)
                .maximumMembers(maximumMembers)
                .interestRate(interestRate)
                .shareValue(shareValue)
                .status(resolveStatus(req.getStatus()))
                .build();

        try {
            loc = locationRepo.save(loc);
        } catch (DataIntegrityViolationException e) {
            log.warn("Duplicate location detected for tenant={}, region={}, subcity={}, woreda={}, kebele={}",
                    req.getTenantId(), region, normalizedSubcity, normalizedWoreda, normalizedKebele);
            throw new IllegalArgumentException(
                    "Location already exists for this tenant with the same region, subcity, woreda, and kebele");
        }

        auditService.log(actorId, "LOCATION_CREATED", "Location", loc.getId(), null, loc.getRegion());
        regionalDistributionService.refreshAfterLocationChange();
        return toResponse(loc);
    }

    @Transactional
    public LocationResponse updateLocation(UUID id, CreateLocationRequest req, String actorId) {
        Location loc = locationRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Location not found: " + id));

        if (!loc.getTenantId().equals(req.getTenantId())) {
            throw new IllegalArgumentException("Cannot change tenant ID for location");
        }

        Map<String, Object> data = fetchTenantData(req.getTenantId());

        String region = extractString(data, "region");
        String subcity = extractString(data, "subcity");
        String woreda = extractString(data, "woreda");
        String kebele = extractString(data, "kebele");
        Integer maximumMembers = (Integer) data.get("maxMembers");
        BigDecimal interestRate = convertToBigDecimal(data.get("interestRate"));
        BigDecimal shareValue = convertToBigDecimal(data.get("shareValue"));

        if (region == null || region.isBlank()) {
            throw new IllegalArgumentException("Region is required on the tenant record");
        }

        String pre = loc.getRegion() + "/" + loc.getSubcity() + "/" + loc.getWoreda() + "/" + loc.getKebele();

        loc.setRegion(region);
        loc.setSubcity((subcity == null || subcity.isBlank()) ? null : subcity);
        loc.setWoreda((woreda == null || woreda.isBlank()) ? null : woreda);
        loc.setKebele((kebele == null || kebele.isBlank()) ? null : kebele);
        loc.setMaximumMembers(maximumMembers);
        loc.setInterestRate(interestRate);
        loc.setShareValue(shareValue);

        if (req.getStatus() != null) {
            loc.setStatus(resolveStatus(req.getStatus()));
        }

        loc = locationRepo.save(loc);
        auditService.log(actorId, "LOCATION_UPDATED", "Location", id, pre, loc.getRegion());
        regionalDistributionService.refreshAfterLocationChange();
        return toResponse(loc);
    }

    @Transactional
    public LocationResponse syncLocationFromTenant(UUID tenantId, String actorId) {
        List<Location> locations = locationRepo.findByTenantId(tenantId);
        if (locations.isEmpty()) {
            throw new NoSuchElementException("No location found for tenant: " + tenantId);
        }

        Map<String, Object> data = fetchTenantData(tenantId);

        String region = extractString(data, "region");
        String subcity = extractString(data, "subcity");
        String woreda = extractString(data, "woreda");
        String kebele = extractString(data, "kebele");
        Integer maximumMembers = (Integer) data.get("maxMembers");
        BigDecimal interestRate = convertToBigDecimal(data.get("interestRate"));
        BigDecimal shareValue = convertToBigDecimal(data.get("shareValue"));

        if (region == null || region.isBlank()) {
            throw new IllegalArgumentException("Region is required on the tenant record");
        }

        Location loc = locations.get(0);
        String pre = loc.getRegion() + "/" + loc.getSubcity() + "/" + loc.getWoreda() + "/" + loc.getKebele();

        loc.setRegion(region);
        loc.setSubcity((subcity == null || subcity.isBlank()) ? null : subcity);
        loc.setWoreda((woreda == null || woreda.isBlank()) ? null : woreda);
        loc.setKebele((kebele == null || kebele.isBlank()) ? null : kebele);
        loc.setMaximumMembers(maximumMembers);
        loc.setInterestRate(interestRate);
        loc.setShareValue(shareValue);

        loc = locationRepo.save(loc);
        auditService.log(actorId, "LOCATION_SYNCED", "Location", loc.getId(), pre, loc.getRegion());
        regionalDistributionService.refreshAfterLocationChange();
        return toResponse(loc);
    }

    @Transactional
    public void deleteLocation(UUID id, String actorId) {
        Location loc = locationRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Location not found: " + id));
        long groupCount = groupRepo.findByLocationId(id).size();
        if (groupCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete location with " + groupCount + " active groups. Reassign groups first.");
        }
        locationRepo.delete(loc);
        auditService.log(actorId, "LOCATION_DELETED", "Location", id, loc.getRegion(), null);
        regionalDistributionService.refreshAfterLocationChange();
    }

    public List<LocationResponse> getAllLocations(UUID tenantId, String region, String status) {
        List<Location> locs;
        if (tenantId != null && status != null) {
            locs = locationRepo.findByTenantIdAndStatus(tenantId, Location.LocationStatus.valueOf(status));
        } else if (tenantId != null && region != null) {
            locs = locationRepo.findByTenantIdAndRegion(tenantId, region);
        } else if (tenantId != null) {
            locs = locationRepo.findByTenantId(tenantId);
        } else if (status != null) {
            locs = locationRepo.findByStatus(Location.LocationStatus.valueOf(status));
        } else if (region != null) {
            locs = locationRepo.findByRegion(region);
        } else {
            locs = locationRepo.findAll();
        }
        return locs.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public LocationResponse getLocationById(UUID id) {
        return locationRepo.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new NoSuchElementException("Location not found: " + id));
    }

    public List<LocationResponse> getLocationsByTenantId(UUID tenantId) {
        return locationRepo.findByTenantId(tenantId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private Map<String, Object> fetchTenantData(UUID tenantId) {
        Optional<Map<String, Object>> tenantOpt = identityServerClient.getTenantById(tenantId);
        if (tenantOpt.isEmpty()) {
            throw new IllegalArgumentException("Tenant not found in identity server: " + tenantId);
        }
        Map<String, Object> tenantMap = tenantOpt.get();
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) tenantMap.get("data");
        if (data == null) {
            throw new IllegalArgumentException("Tenant details are empty in identity server response");
        }
        return data;
    }

    private String extractString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) return null;
        String str = value.toString().trim();
        return str.isEmpty() ? null : str;
    }

    private LocationResponse toResponse(Location loc) {
        return LocationResponse.builder()
                .id(loc.getId())
                .tenantId(loc.getTenantId())
                .region(loc.getRegion())
                .subcity(loc.getSubcity())
                .woreda(loc.getWoreda())
                .kebele(loc.getKebele())
                .maximumMembers(loc.getMaximumMembers())
                .interestRate(loc.getInterestRate())
                .shareValue(loc.getShareValue())
                .status(loc.getStatus().name())
                .createdAt(loc.getCreatedAt())
                .build();
    }

    private BigDecimal convertToBigDecimal(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (value instanceof Number) return BigDecimal.valueOf(((Number) value).doubleValue());
        if (value instanceof String) {
            try {
                return new BigDecimal((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private Location.LocationStatus resolveStatus(String status) {
        if (status == null || status.isBlank()) return Location.LocationStatus.ACTIVE;
        try {
            return Location.LocationStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid status value '{}', defaulting to ACTIVE", status);
            return Location.LocationStatus.ACTIVE;
        }
    }
}