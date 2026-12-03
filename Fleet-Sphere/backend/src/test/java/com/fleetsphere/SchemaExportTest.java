package com.fleetsphere;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action=create",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.create-source=metadata",
        "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.create-target=target/generated-schema.sql",
        "fleet.seed.enabled=false"
})
@ActiveProfiles("test")
class SchemaExportTest {

    @Test
    void schemaIsGenerated() {
    }
}
