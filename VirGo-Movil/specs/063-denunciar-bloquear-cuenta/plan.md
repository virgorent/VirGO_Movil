# Plan — 063

1. Dominio `SafetyRepository` (`Safety.kt`), red `SafetyApi` y DTOs, datos `SafetyRepositoryImpl`, fake en `core:testing`.
2. `SafetyViewModel` + `ReportBlockActions` (diálogos) inyectados con `LocalSafetyActions` para que las pantallas se prueben sin Hilt.
3. `AccountSettingsViewModel` + `AccountSettingsSection` en Perfil mediante `LocalAccountSettings`.
4. `SessionEndReason.PASSWORD_CHANGED` con su aviso; `MessagesUiState.blocked` para el `403`.
