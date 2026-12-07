package dev.template.api.common.security;

import java.util.Optional;

/** Implemented by the auth domain: resolves an opaque access token to a principal. */
public interface AccessTokenAuthenticator {

    Optional<UserPrincipal> authenticate(String accessToken);
}
