package mx.virgo.app.workspace

import org.junit.Assert.assertEquals
import org.junit.Test

/** `059` RF-05 y CA-05: una ruta sin pantalla abre «Avisos», nunca una sección «Próximamente». */
class UnknownRouteTest {
    @Test
    fun unknownRouteOpensNoticesForEveryRole() {
        DemoRole.entries.forEach { role ->
            assertEquals(role.name, WorkspaceScreen.NOTICES, workspaceScreen(role, "ruta-que-no-existe"))
        }
    }
}
