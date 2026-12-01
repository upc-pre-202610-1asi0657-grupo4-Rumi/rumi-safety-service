package com.rumi.safety.infrastructure.web;

import com.rumi.safety.SafetyFixtures;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Every request of the test carries the headers that rumi-api-gateway sets for a resident of the test building
 * (T11 rejects requests without them); a test overrides one by sending it. The authorization itself is tested in
 * SafetyAuthorizationTest.
 */
@TestConfiguration(proxyBeanMethods = false)
class ResidentOfTheTestBuilding {

    @Bean
    MockMvcBuilderCustomizer gatewayHeaders() {
        return builder -> builder.defaultRequest(get("/")
                .header("X-User-Id", SafetyFixtures.RESIDENT_ID.toString())
                .header("X-Role", "RESIDENT")
                .header("X-Building-Id", SafetyFixtures.BUILDING_ID.toString()));
    }
}
