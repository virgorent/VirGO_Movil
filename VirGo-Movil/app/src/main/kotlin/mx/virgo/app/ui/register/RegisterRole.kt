package mx.virgo.app.ui.register

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoAnimatedIcon
import mx.virgo.core.designsystem.components.VirGoIconKind
import mx.virgo.core.designsystem.theme.VirGoFieldLine
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoLilacSoft
import mx.virgo.core.domain.AccountRole

private val RoleContainerShape = RoundedCornerShape(16.dp)
private val RoleChipShape = RoundedCornerShape(12.dp)
private val RoleSelectedFill = Color(0xFFF7F5FF)
private val RadioIdle = Color(0xFFCFCBE3)
private val RoleChipMinHeight = 48.dp
private val NoteShape = RoundedCornerShape(10.dp)
private val NoteAmber = Color(0xFFFFF8E9)
private val NoteAmberText = Color(0xFF7A520F)
private val NoteAmberBorder = Color(0xFFF3DEAE)

enum class RegisterRole(
    val labelRes: Int,
    val noteRes: Int?,
    /** Rol que se envía al servidor al crear la cuenta (002 RF-01). */
    val accountRole: AccountRole,
    val hintRes: Int,
    val icon: VirGoIconKind,
) {
    CLIENT(
        R.string.register_role_client,
        null,
        AccountRole.CLIENT,
        R.string.register_role_client_hint,
        VirGoIconKind.PARTY,
    ),
    OWNER(
        R.string.register_role_owner,
        R.string.register_role_note_owner,
        AccountRole.OWNER,
        R.string.register_role_owner_hint,
        VirGoIconKind.PIN,
    ),
    PROVIDER(
        R.string.register_role_provider,
        R.string.register_role_note_provider,
        AccountRole.PROVIDER,
        R.string.register_role_provider_hint,
        VirGoIconKind.SPARKLE,
    ),
}

/** 042: tarjetas de rol con ícono animado, descripción y radio; la elegida lleva borde índigo. */
@Composable
internal fun RolePicker(
    selected: RegisterRole,
    onSelected: (RegisterRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupLabel = stringResource(R.string.register_role_group)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = groupLabel }
                .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RegisterRole.entries.forEach { item ->
            RoleCard(item, selected = item == selected, onClick = { onSelected(item) })
        }
    }
}

@Composable
private fun RoleCard(
    role: RegisterRole,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = RoleChipMinHeight)
                .clip(RoleContainerShape)
                .background(if (selected) RoleSelectedFill else MaterialTheme.colorScheme.surface)
                .border(
                    if (selected) 2.dp else 1.5.dp,
                    if (selected) VirGoIndigo else VirGoFieldLine,
                    RoleContainerShape,
                ).selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoleChipShape).background(VirGoLilacSoft), contentAlignment = Alignment.Center) {
            VirGoAnimatedIcon(role.icon, tint = VirGoIndigo, size = 22.dp, animated = selected)
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(role.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(role.hintRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            Modifier
                .size(18.dp)
                .border(if (selected) 5.dp else 2.dp, if (selected) VirGoIndigo else RadioIdle, CircleShape),
        )
    }
}

@Composable
internal fun RoleNote(
    role: RegisterRole,
    modifier: Modifier = Modifier,
) {
    val noteRes = role.noteRes ?: return
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(noteRes),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(NoteShape)
                .background(NoteAmber)
                .border(1.dp, NoteAmberBorder, NoteShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelSmall,
        color = NoteAmberText,
    )
}
