package dev.template.api.common.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearer";
    public static final String PROBLEM_SCHEMA = "ProblemDetail";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("Template API").version("v1"))
                .components(new Components()
                        .addSecuritySchemes(
                                BEARER,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("opaque")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** Every operation gets a {@code default} ProblemDetail response: orval uses it as the error type. */
    @Bean
    OpenApiCustomizer problemDetailDefaultResponse() {
        return openApi -> {
            // Registered here, after springdoc has pruned the schemas no operation referenced yet.
            openApi.getComponents().addSchemas(PROBLEM_SCHEMA, problemSchema());
            if (openApi.getPaths() == null) return;
            openApi.getPaths().values().forEach(path -> path.readOperations().forEach(OpenApiConfig::addDefault));
        };
    }

    private static void addDefault(Operation operation) {
        Schema<?> ref = new Schema<>().$ref("#/components/schemas/" + PROBLEM_SCHEMA);
        ApiResponse response = new ApiResponse()
                .description("Error (RFC 9457 ProblemDetail)")
                .content(new Content().addMediaType("application/problem+json", new MediaType().schema(ref)));
        operation.getResponses().addApiResponse("default", response);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Schema<?> problemSchema() {
        Schema errors = new ObjectSchema()
                .description("Field errors: field name to a list of stable codes")
                .additionalProperties(new ArraySchema().items(new StringSchema()));
        return new ObjectSchema()
                .addProperty("type", new StringSchema())
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema())
                .addProperty("code", new StringSchema().description("Stable error code, translated by clients"))
                .addProperty("errors", errors)
                .required(List.of("status", "code"));
    }
}
