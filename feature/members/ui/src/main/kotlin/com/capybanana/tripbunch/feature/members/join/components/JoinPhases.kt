package com.capybanana.tripbunch.feature.members.join.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.GroupedList
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.component.RadioRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.StateIllustration
import com.capybanana.tripbunch.designsystem.component.TagTone
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.format.formatTime
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.members.join.JoinIntent
import com.capybanana.tripbunch.feature.members.join.JoinUiState
import com.capybanana.tripbunch.feature.members.join.components.HandoffIllustration
import com.capybanana.tripbunch.feature.members.join.components.JoinStep
import com.capybanana.tripbunch.feature.members.join.components.JoinSteps
import com.capybanana.tripbunch.feature.members.join.components.StepState
import com.capybanana.tripbunch.trip.domain.TripRules
import kotlinx.datetime.TimeZone

@Composable
internal fun ColumnScope.ChooseName(state: JoinUiState, onIntent: (JoinIntent) -> Unit) {
    val placeholders = state.preview?.unclaimedPlaceholders.orEmpty()
    Text(
        stringResource(R.string.join_who_are_you),
        style = TripTheme.typography.titleSmall,
        color = TripTheme.colors.onSurface,
        modifier = Modifier.padding(top = TripTheme.spacing.sm),
    )
    if (placeholders.isNotEmpty()) {
        GroupedList(placeholders) { member ->
            RadioRow(
                selected = state.selected == member.id,
                onClick = { onIntent(JoinIntent.Select(member.id)) },
                title = member.displayName,
                leading = { MemberAvatar(member.displayName, member.id.value) },
            )
        }
    }
    SectionHeader(stringResource(R.string.join_not_in_list))
    TripTextField(
        value = state.newName,
        onValueChange = { if (it.length <= TripRules.MEMBER_NAME_MAX) onIntent(JoinIntent.NewNameChanged(it)) },
        placeholder = stringResource(R.string.join_new_name),
        leadingIcon = TripIcons.UserPlus,
        error = state.nameError?.resolve(),
        helper = state.preview?.let { stringResource(R.string.join_new_name_hint, it.ownerName) },
    )
}

internal val INVALID_TOP = 80.dp

@Composable
internal fun ColumnScope.Pending(state: JoinUiState) {
    val preview = state.preview ?: return
    val request = state.request ?: return
    // Wireframe `.hero-wait`: 16dp block fading secondary container → surface, 20/14/18 padding, 6dp gaps.
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TripTheme.radius.lg))
            .background(Brush.verticalGradient(listOf(TripTheme.colors.secondaryContainer, TripTheme.colors.surfaceContainerLowest)))
            .padding(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HandoffIllustration()
        Text(stringResource(R.string.join_pending, preview.ownerName), style = TripTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 26.sp), color = TripTheme.colors.onSurface)
        TripTag(stringResource(R.string.join_you_chose, request.displayName), icon = TripIcons.User, tone = TagTone.Warning)
    }
    JoinSteps(
        listOf(
            // Sent time follows the device zone: it is not trip data (CODING_RULES §6.1).
            JoinStep(stringResource(R.string.join_step_sent, request.createdAt.formatTime(TimeZone.currentSystemDefault())), "", StepState.DONE),
            JoinStep(
                stringResource(R.string.join_step_waiting, preview.ownerName),
                stringResource(R.string.join_step_waiting_hint, preview.ownerName),
                StepState.CURRENT,
            ),
            JoinStep(stringResource(R.string.join_step_enter), stringResource(R.string.join_step_enter_hint), StepState.TODO),
        ),
    )
}

@Composable
internal fun ColumnScope.Rejected(state: JoinUiState) {
    val preview = state.preview ?: return
    Column(
        Modifier.fillMaxWidth().padding(vertical = TripTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
    ) {
        StateIllustration(R.drawable.illo_request_declined)
        Text(stringResource(R.string.join_rejected), style = TripTheme.typography.titleCard, color = TripTheme.colors.onSurface)
        val name = state.request?.displayName.orEmpty()
        Text(
            if (state.request?.isPlaceholderTaken == true) {
                stringResource(R.string.join_rejected_taken_body, name)
            } else {
                stringResource(R.string.join_rejected_body, preview.ownerName, name)
            },
            style = TripTheme.typography.bodyMedium,
            color = TripTheme.colors.onSurfaceVariant,
        )
    }
}
