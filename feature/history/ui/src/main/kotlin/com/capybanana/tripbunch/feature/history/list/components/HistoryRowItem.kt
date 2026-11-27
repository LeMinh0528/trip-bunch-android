package com.capybanana.tripbunch.feature.history.list.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.capybanana.tripbunch.designsystem.component.IconTile
import com.capybanana.tripbunch.designsystem.component.ListRow
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.history.domain.model.HistoryEntry
import com.capybanana.tripbunch.history.domain.model.HistoryRow
import com.capybanana.tripbunch.history.domain.model.HistoryTarget
import kotlinx.datetime.TimeZone

/**
 * One activity: actor avatar (settings tile for "Hệ thống"), sentence, time in the trip zone. Read-only: no edit or
 * delete affordance (FR-HIS-02). A group expands into its entries; deleted targets have no chevron / tap.
 */
@Composable
internal fun HistoryRowItem(
    row: HistoryRow,
    timeZone: TimeZone,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: (HistoryTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = row.first
    val target = entry.target?.takeIf { it.isOpenable }
    val chevron: (@Composable RowScope.() -> Unit)? = if (row.isGroup) {
        { Icon(if (expanded) TripIcons.ChevronUp else TripIcons.ChevronDown, contentDescription = null, tint = TripTheme.colors.onSurfaceVariant) }
    } else {
        null
    }
    val onClick: (() -> Unit)? = when {
        row.isGroup -> onToggle
        target != null -> ({ onOpen(target) })
        else -> null
    }
    Column(modifier) {
        ListRow(
            title = entry.sentence(row.entries.size),
            subtitle = entry.occurredAt.formatTime(timeZone),
            leading = { ActorAvatar(entry) },
            trailing = chevron,
            onClick = onClick,
        )
        if (row.isGroup && expanded) {
            row.entries.forEach { child ->
                val childTarget = child.target?.takeIf { it.isOpenable }
                ListRow(
                    title = child.sentence(),
                    subtitle = child.occurredAt.formatTime(timeZone),
                    modifier = Modifier.padding(start = CHILD_INDENT),
                    onClick = childTarget?.let { { onOpen(it) } },
                )
            }
        }
    }
}

@Composable
private fun ActorAvatar(entry: HistoryEntry) {
    val memberId = entry.actor.memberId
    if (memberId == null) {
        IconTile(TripIcons.Settings, size = 34.dp)
    } else {
        MemberAvatar(entry.actorName(), memberId.value)
    }
}

private val CHILD_INDENT = 46.dp

@TripPreviews
@Composable
private fun HistoryRowPreview() = TripPreview {
    Column {
        PreviewData.rows.forEach { HistoryRowItem(it, PreviewData.zone, expanded = it.isGroup, onToggle = {}, onOpen = {}) }
    }
}
