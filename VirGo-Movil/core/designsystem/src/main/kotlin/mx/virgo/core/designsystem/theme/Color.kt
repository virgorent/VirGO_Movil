package mx.virgo.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// 042 «Listón»: paleta viva. Los tonos «Strong» son los que llevan texto blanco encima (AA 4.5:1).
val VirGoIndigo = Color(0xFF3B2FE0)
val VirGoLilac = Color(0xFF8F7BFF)
val VirGoViolet = Color(0xFF7B5CFF)
val VirGoLilacSoft = Color(0xFFEDE9FF)
val VirGoPageSoft = Color(0xFFF6F5FB)
val VirGoFieldLine = Color(0xFFE4E1F2)
val VirGoMutedInk = Color(0xFF6C6888)
val VirGoPink = Color(0xFFFF3D6E)
val VirGoPinkStrong = Color(0xFFE11D5A)
val VirGoSun = Color(0xFFFFC531)
val VirGoOnSun = Color(0xFF3D2A00)
val VirGoTeal = Color(0xFF00B8A9)
val VirGoTealStrong = Color(0xFF009B8F)
val VirGoTealText = Color(0xFF00796E)
val VirGoNight = Color(0xFF120D3D)
val VirGoIndigoNight = Color(0xFF2A1F8A)
val VirGoNightPink = Color(0xFFFF6E92)

val VirGoPurple = Color(0xFF6366F1)
val VirGoPurpleDark = Color(0xFF4F46E5)
val VirGoPurpleContainer = Color(0xFFEFEFFF)
val VirGoPurpleLight = Color(0xFFF3F0FF)

val VirGoInk = Color(0xFF18191F)
val VirGoMuted = Color(0xFF747782)
val VirGoLine = Color(0xFFE9E9ED)
val VirGoSoft = Color(0xFFF7F7F9)
val VirGoCoral = Color(0xFFFF6B6B)
val VirGoCoralContainer = Color(0xFFFFF0EF)

// Keep the prototype swatches above; use these variants where normal text needs AA.
val AccessibleMuted = Color(0xFF686B76)
val AccessibleOutline = Color(0xFF858894)
val AccessibleError = Color(0xFFBA1A1A)
val DarkPrimary = Color(0xFFA08FFF) // 042: lila vivo que mantiene 4.5:1 sobre Slate800
val DarkOnPrimary = VirGoNight
val DarkMuted = Color(0xFFC5C6D0)
val DarkOutline = Color(0xFF9294A2)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)

// Existing consumers retain these token names during the screen-by-screen migration.
val Slate900 = VirGoInk
val Slate800 = Color(0xFF1E293B)
val Slate700 = Color(0xFF334155)
val Slate500 = AccessibleMuted
val Slate400 = Color(0xFF94A3B8)
val Slate200 = VirGoLine
val Slate100 = VirGoSoft
val Slate50 = Color(0xFFF8FAFC)

val InputBackground = VirGoSoft
val CardBackground = Color(0xFFFFFFFF)

val SuccessGreen = Color(0xFF21A668)
val ErrorRed = Color(0xFFEB5757)
val WarningYellow = Color(0xFFE6A937)
