package dev.template.api.user;

import java.util.Set;
import java.util.TreeSet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserMapper {

    @Mapping(target = "emailVerified", expression = "java(user.getEmailVerifiedAt() != null)")
    @Mapping(target = "twoFactorEnabled", expression = "java(user.isTwoFactorEnabled())")
    @Mapping(target = "permissions", expression = "java(permissionValues(user))")
    UserResponse toResponse(User user);

    default Set<String> permissionValues(User user) {
        Set<String> values = new TreeSet<>();
        user.permissions().forEach(p -> values.add(p.value()));
        return values;
    }
}
