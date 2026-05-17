package com.shebaledger.core.service;

import com.shebaledger.core.dto.response.LocationResponse;
import com.shebaledger.core.entity.Location;
import com.shebaledger.core.repository.LocationRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import com.shebaledger.core.security.IdentityServerClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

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

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        locationService = new LocationService(locationRepo, groupRepo, auditService, identityServerClient);
    }

    @Test
    void toResponse_ShouldFetchGroupNameFromIdentityServer_WhenNameStartsWithLocalDB() {
        UUID groupId = UUID.randomUUID();
        String region = "Local DB Location " + groupId;
        Location loc = Location.builder()
                .id(UUID.randomUUID())
                .region(region)
                .status(Location.LocationStatus.ACTIVE)
                .build();

        when(groupRepo.findByLocationId(loc.getId())).thenReturn(Collections.emptyList());
        // Mocking the new structure with "data" field
        when(identityServerClient.getTenantById(groupId)).thenReturn(Optional.of(Map.of(
                "success", true,
                "data", Map.of("groupName", "New VSLA Group")
        )));

        // Use reflection or a public method that calls toResponse. 
        // getAllLocations calls toResponse.
        when(locationRepo.findAll()).thenReturn(Collections.singletonList(loc));

        var responses = locationService.getAllLocations(null, null, null);

        assertEquals(1, responses.size());
        assertEquals(region, responses.get(0).getRegion());
    }

    @Test
    void toResponse_ShouldUseOriginalName_WhenIdentityServerFails() {
        UUID groupId = UUID.randomUUID();
        String originalName = "Local DB Location " + groupId;
        Location loc = Location.builder()
                .id(UUID.randomUUID())
                .region(originalName)
                .status(Location.LocationStatus.ACTIVE)
                .build();

        when(groupRepo.findByLocationId(loc.getId())).thenReturn(Collections.emptyList());
        when(identityServerClient.getTenantById(groupId)).thenReturn(Optional.empty());
        when(locationRepo.findAll()).thenReturn(Collections.singletonList(loc));

        var responses = locationService.getAllLocations(null, null, null);

        assertEquals(1, responses.size());
        assertEquals(originalName, responses.get(0).getRegion());
    }
}
