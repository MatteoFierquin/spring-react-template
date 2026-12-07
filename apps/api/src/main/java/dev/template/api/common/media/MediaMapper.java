package dev.template.api.common.media;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(uses = MediaUrlResolver.class)
public interface MediaMapper {

    @Mapping(target = "url", source = "media", qualifiedByName = "mediaUrl")
    @Mapping(target = "expiresAt", source = "media", qualifiedByName = "mediaUrlExpiresAt")
    MediaResponse toResponse(Media media);
}
