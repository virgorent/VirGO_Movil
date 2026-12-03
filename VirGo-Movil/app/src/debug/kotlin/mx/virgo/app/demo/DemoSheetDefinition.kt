package mx.virgo.app.demo

import androidx.annotation.StringRes
import mx.virgo.app.workspace.DemoRole

data class DemoSheetDefinition(
    val id: String,
    val route: String,
    @param:StringRes val title: Int,
    val roles: Set<DemoRole> = setOf(DemoRole.CLIENT),
)
