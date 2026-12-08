package dev.template.api.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** Containers shared by every integration test (one Spring context, started once). */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(
                DockerImageName.parse("docker.io/library/postgres:18-alpine").asCompatibleSubstituteFor("postgres"));
    }

    @Bean
    GarageContainer garage() {
        return new GarageContainer();
    }

    @Bean
    DynamicPropertyRegistrar storageProperties(GarageContainer garage) {
        return registry -> {
            registry.add("app.storage.endpoint", garage::s3Endpoint);
            registry.add("app.storage.region", () -> "garage");
            registry.add("app.storage.bucket", () -> GarageContainer.BUCKET);
            registry.add("app.storage.access-key", () -> GarageContainer.ACCESS_KEY);
            registry.add("app.storage.secret-key", () -> GarageContainer.SECRET_KEY);
        };
    }
}
