package dev.template.api.auth;

/** Client platform. WEB sessions get their refresh token in an httpOnly cookie. */
@io.swagger.v3.oas.annotations.media.Schema(enumAsRef = true)
public enum Platform {
    IOS,
    ANDROID,
    WEB
}
