package dev.template.api.common.media;

import dev.template.api.common.error.ApiException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Registry of {@link MediaOwnerResolver} beans, by owner type. */
@Component
public class MediaOwners {

    private final Map<String, MediaOwnerResolver> resolvers;

    public MediaOwners(List<MediaOwnerResolver> resolvers) {
        this.resolvers =
                resolvers.stream().collect(Collectors.toMap(MediaOwnerResolver::ownerType, Function.identity()));
    }

    public MediaOwnerResolver resolver(String ownerType) {
        MediaOwnerResolver resolver = resolvers.get(ownerType);
        if (resolver == null) throw ApiException.field("ownerType", MediaErrors.UNKNOWN_OWNER_TYPE);
        return resolver;
    }

    public MediaCollection collection(MediaOwnerResolver resolver, String name) {
        return Arrays.stream(resolver.collections())
                .filter(c -> c.collectionName().equals(name))
                .findFirst()
                .orElseThrow(() -> ApiException.field("collection", MediaErrors.UNKNOWN_COLLECTION));
    }
}
