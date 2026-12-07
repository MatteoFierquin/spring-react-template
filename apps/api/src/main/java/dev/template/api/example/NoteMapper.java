package dev.template.api.example;

import dev.template.api.common.media.Media;
import dev.template.api.common.media.MediaMapper;
import dev.template.api.example.NoteDtos.NoteResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(uses = MediaMapper.class)
public interface NoteMapper {

    @Mapping(target = "id", source = "note.id")
    @Mapping(target = "ownerId", source = "note.ownerId")
    @Mapping(target = "createdAt", source = "note.createdAt")
    @Mapping(target = "cover", source = "cover")
    NoteResponse toResponse(Note note, Media cover);
}
