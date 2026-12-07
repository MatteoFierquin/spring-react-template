package dev.template.api;

import static org.assertj.core.api.Assertions.assertThat;

import dev.template.api.support.IntegrationTest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Fails the build if an endpoint lacks an explicit {@code operationId} or {@code @Tag}. */
class OperationIdTest extends IntegrationTest {

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapping;

    @Test
    void everyEndpointHasOperationIdAndTag() {
        List<String> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        mapping.getHandlerMethods().forEach((info, handler) -> {
            Class<?> type = handler.getBeanType();
            if (!type.getPackageName().startsWith("dev.template.api")) return;
            String where = type.getSimpleName() + "#" + handler.getMethod().getName();
            Operation op = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), Operation.class);
            if (op == null || op.operationId().isBlank()) {
                problems.add(where + ": missing @Operation(operationId)");
            } else if (!seen.add(op.operationId())) {
                problems.add(where + ": duplicate operationId " + op.operationId());
            }
            boolean tagged = AnnotatedElementUtils.hasAnnotation(type, Tag.class)
                    || AnnotatedElementUtils.hasAnnotation(handler.getMethod(), Tag.class);
            if (!tagged) problems.add(where + ": missing @Tag");
        });
        assertThat(problems).isEmpty();
    }
}
