package dev.template.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import dev.template.api.support.IntegrationTest;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;

/**
 * Writes {@code openapi.json} at the module root. The file is committed: it is the contract the
 * front-end client ({@code packages/api-client}) is generated from. Run via {@code bun run api:generate}.
 */
class OpenApiExportTest extends IntegrationTest {

    @Test
    void exportOpenApi() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        JsonNode tree = json.readTree(body);
        if (tree instanceof tools.jackson.databind.node.ObjectNode root) {
            root.remove("servers");
        }
        String pretty = json.writer().with(SerializationFeature.INDENT_OUTPUT).writeValueAsString(tree) + "\n";
        Files.writeString(Path.of("openapi.json"), pretty);
    }
}
