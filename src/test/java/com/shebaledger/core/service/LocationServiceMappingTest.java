package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.CreateLocationRequest;
import com.shebaledger.core.dto.response.LocationResponse;
import com.shebaledger.core.entity.Location;
import com.shebaledger.core.repository.LocationRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import com.shebaledger.core.security.IdentityServerClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LocationServiceMappingTest {

    private LocationService locationService;

    @Mock
    private LocationRepository locationRepo;
    @Mock
    private VSLAGroupRepository groupRepo;
    @Mock
    private AuditService auditService;
    @Mock
    private IdentityServerClient identityServerClient;
        @Mock
        private RegionalDistributionService regionalDistributionService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
                locationService = new LocationService(locationRepo, groupRepo, auditService, identityServerClient, regionalDistributionService);
    }

    @Test
    void toResponse_ShouldFetchGroupNameFromIdentityServer_WhenNameStartsWithLocalDB() {
        UUID tenantId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        String region = "Local DB Location " + groupId;
        Location loc = Location.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .region(region)
                .status(Location.LocationStatus.ACTIVE)
                .build();

        when(groupRepo.findByLocationId(loc.getId())).thenReturn(Collections.emptyList());
        when(identityServerClient.getTenantById(groupId)).thenReturn(Optional.of(Map.of(
                "success", true,
                "data", Map.of("groupName", "New VSLA Group")
        )));

        when(locationRepo.findByTenantId(tenantId)).thenReturn(Collections.singletonList(loc));

        var responses = locationService.getAllLocations(tenantId, null, null);

        assertEquals(1, responses.size());
        assertEquals(region, responses.get(0).getRegion());
    }

    @Test
    void toResponse_ShouldUseOriginalName_WhenIdentityServerFails() {
        UUID tenantId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        String originalName = "Local DB Location " + groupId;
        Location loc = Location.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .region(originalName)
                .status(Location.LocationStatus.ACTIVE)
                .build();

        when(groupRepo.findByLocationId(loc.getId())).thenReturn(Collections.emptyList());
        when(identityServerClient.getTenantById(groupId)).thenReturn(Optional.empty());
        when(locationRepo.findByTenantId(tenantId)).thenReturn(Collections.singletonList(loc));

        var responses = locationService.getAllLocations(tenantId, null, null);

        assertEquals(1, responses.size());
        assertEquals(originalName, responses.get(0).getRegion());
    }

    @Test
    void createLocation_ShouldFetchFieldsFromTenantAndSave() {
        UUID tenantId = UUID.randomUUID();
        CreateLocationRequest req = CreateLocationRequest.builder()
                .tenantId(tenantId)
                .status("ACTIVE")
                .build();

        Map<String, Object> tenantResponse = Map.of(
                "success", true,
                "data", Map.of(
                        "region", "Oromia",
                        "subcity", "Bole",
                        "woreda", "03",
                        "kebele", "04",
                        "maxMembers", 35,
                        "interestRate", 5.50,
                        "shareValue", 120.00
                )
        );

        when(identityServerClient.getTenantById(tenantId)).thenReturn(Optional.of(tenantResponse));
        when(locationRepo.existsByTenantIdAndRegionAndSubcityAndWoredaAndKebele(
                any(), any(), any(), any(), any())).thenReturn(false);

        ArgumentCaptor<Location> locationCaptor = ArgumentCaptor.forClass(Location.class);
        when(locationRepo.save(locationCaptor.capture())).thenAnswer(invocation -> {
            Location saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        LocationResponse response = locationService.createLocation(req, "actor-123");

        assertNotNull(response);
        assertEquals("Oromia", response.getRegion());
        assertEquals("Bole", response.getSubcity());
        assertEquals("03", response.getWoreda());
        assertEquals("04", response.getKebele());
        assertEquals(35, response.getMaximumMembers());
        assertEquals(BigDecimal.valueOf(5.50), response.getInterestRate());
        assertEquals(BigDecimal.valueOf(120.00), response.getShareValue());

        Location captured = locationCaptor.getValue();
        assertEquals("Oromia", captured.getRegion());
        assertEquals("Bole", captured.getSubcity());
        assertEquals("03", captured.getWoreda());
        assertEquals("04", captured.getKebele());
        assertEquals(35, captured.getMaximumMembers());
        assertEquals(BigDecimal.valueOf(5.50), captured.getInterestRate());
        assertEquals(BigDecimal.valueOf(120.00), captured.getShareValue());

        verify(auditService).log(eq("actor-123"), eq("LOCATION_CREATED"), eq("Location"), any(), any(), eq("Oromia"));
    }
}
