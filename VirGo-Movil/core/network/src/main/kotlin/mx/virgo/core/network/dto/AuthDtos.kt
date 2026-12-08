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
