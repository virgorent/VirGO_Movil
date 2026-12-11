package mx.virgo.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
    val device: String? = null,
)

@Serializable
data class LoginResponseDto(
    val accessToken: String,
    val tokenType: String,
    val expiresIn: Long,
    val refreshToken: String,
    val refreshTokenExpiresAt: String,
    val user: UserDto,
)

/** `058`: cuerpo de `POST /api/v1/auth/refresh` (backend `013`). */
@Serializable
data class RefreshRequestDto(
    val refreshToken: String,
)

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
)

@Serializable
data class ForgotPasswordRequestDto(
    val email: String,
)

@Serializable
data class EmailVerifyRequestDto(
    val email: String,
    val code: String,
)

@Serializable
data class ResetPasswordRequestDto(
    val email: String,
    val code: String,
    val password: String,
)

@Serializable
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String,
    val phone: String,
    /** `client`, `owner` o `provider` (002 RF-01; backend PR #44). Un backend sin #44 lo ignora. */
    val role: String,
)

@Serializable
data class RegisterResponseDto(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val isVerified: Boolean,
)

/**
 * `066`: respuesta de `POST /auth/login` y `POST /auth/mfa/verify` (backend `113`). Sin MFA trae los tokens;
 * con MFA activo solo trae el reto (`mfaRequired`, `mfaToken`, `expiresInSeconds`). Un backend sin `113`
 * no manda `mfaRequired` y cuenta como `false`.
 */
@Serializable
data class LoginResultDto(
    val mfaRequired: Boolean = false,
    val mfaToken: String? = null,
    val expiresInSeconds: Long? = null,
    val accessToken: String? = null,
    val tokenType: String? = null,
    val expiresIn: Long? = null,
    val refreshToken: String? = null,
    val refreshTokenExpiresAt: String? = null,
    val user: UserDto? = null,
) {
    // El reto y los tokens nunca deben salir en un log.
    override fun toString(): String = "LoginResultDto(mfaRequired=$mfaRequired)"
}

/** `066`: cuerpo de `POST /auth/mfa/verify`. */
@Serializable
data class MfaVerifyRequestDto(
    val mfaToken: String,
    val code: String,
) {
    override fun toString(): String = "MfaVerifyRequestDto(***)"
}

/** `066`: cuerpo de `POST /auth/mfa/resend`. */
@Serializable
data class MfaTokenDto(
    val mfaToken: String,
) {
    override fun toString(): String = "MfaTokenDto(***)"
}

/** `066`: cuerpo de `POST /users/me/mfa/confirm`. */
@Serializable
data class MfaCodeDto(
    val code: String,
) {
    override fun toString(): String = "MfaCodeDto(***)"
}

/** `066`: cuerpo de `POST /users/me/mfa/disable`. */
@Serializable
data class MfaDisableDto(
    val password: String,
) {
    override fun toString(): String = "MfaDisableDto(***)"
}
