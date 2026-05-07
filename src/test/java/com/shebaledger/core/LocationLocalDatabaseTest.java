package com.shebaledger.core;

import com.africastalking.SmsService;
import com.shebaledger.core.entity.Location;
import com.shebaledger.core.repository.LocationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:locationTestDb;MODE=PostgreSQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS public",
                "spring.quartz.job-store-type=memory",
                "spring.quartz.properties.org.quartz.jobStore.class=org.quartz.simpl.RAMJobStore",
                "spring.autoconfigure.exclude=org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreAutoConfiguration"
        })
@Import(com.shebaledger.test.config.ChatbotTestConfig.class)
@ActiveProfiles("local")
class LocationLocalDatabaseTest {

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private Environment environment;

    @MockitoBean
    private SmsService smsService;

    @Test
    void savedLocationUsesVslaName() {
        String datasourceUrl = environment.getProperty("spring.datasource.url");
        assertNotNull(datasourceUrl, "Local datasource URL should be configured");
        assertTrue(datasourceUrl.startsWith("jdbc:h2:mem:"), "Test profile should use an isolated in-memory database");

        String vslaName = "VSLA " + UUID.randomUUID();
        Location saved = locationRepository.saveAndFlush(Location.builder()
                .locationName(vslaName)
                .region("Addis Ababa")
                .status(Location.LocationStatus.ACTIVE)
                .build());

        assertNotNull(saved.getId(), "Saved location should get an id");
        assertEquals(vslaName, saved.getLocationName(), "Location name should match the VSLA name");
        assertTrue(locationRepository.findById(saved.getId()).isPresent(), "Saved location should be readable from the local database");
        assertTrue(locationRepository.findByLocationName(vslaName).isPresent(), "Saved location should be queryable by the VSLA name");
    }
}

