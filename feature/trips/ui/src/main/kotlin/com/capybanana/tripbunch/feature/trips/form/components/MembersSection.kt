package com.capybanana.tripbunch.feature.trips.form.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.AvatarSize
import com.capybanana.tripbunch.designsystem.component.GroupedSection
import com.capybanana.tripbunch.designsystem.component.ListDivider
import com.capybanana.tripbunch.designsystem.component.MemberRow
import com.capybanana.tripbunch.designsystem.component.SectionHeader
import com.capybanana.tripbunch.designsystem.component.TopBarIconButton
import com.capybanana.tripbunch.designsystem.component.TripButton
import com.capybanana.tripbunch.designsystem.component.TripButtonSize
import com.capybanana.tripbunch.designsystem.component.TripButtonStyle
import com.capybanana.tripbunch.designsystem.component.TripTag
import com.capybanana.tripbunch.designsystem.component.TripTextField
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.preview.TripPreview
import com.capybanana.tripbunch.designsystem.preview.TripPreviews
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.trip.domain.MemberNameError

/** Create mode only: me as Owner (fixed) + placeholder names, unique in the group (FR-MEM-04). */
@Composable
internal fun MembersSection(
    ownerName: String,
    placeholders: List<String>,
    input: String,
    error: MemberNameError?,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionHeader(stringResource(R.string.trf_field_members))
        GroupedSection {
            MemberRow(ownerName, memberKey = "owner", isMe = true, avatarSize = AvatarSize.Small) {
                TripTag(stringResource(R.string.mem_role_owner))
            }
            placeholders.forEach { name ->
                ListDivider()
                MemberRow(name, memberKey = name, isPlaceholder = true, avatarSize = AvatarSize.Small) {
                    TopBarIconButton(TripIcons.Close, stringResource(R.string.gap_trf_remove_member, name), { onRemove(name) })
                }
            }
            ListDivider()
            Row(
                Modifier.padding(vertical = TripTheme.spacing.sm),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(TripTheme.spacing.sm),
            ) {
                TripTextField(
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = stringResource(R.string.gap_trf_member_placeholder),
                    leadingIcon = TripIcons.UserPlus,
                    error = when (error) {
                        null -> null
                        MemberNameError.TAKEN -> stringResource(R.string.trf_error_duplicate_name)
                        MemberNameError.REQUIRED, MemberNameError.TOO_LONG -> null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAdd() }),
                    modifier = Modifier.weight(1f),
                )
                TripButton(
                    stringResource(R.string.trf_add_member),
                    onAdd,
                    style = TripButtonStyle.Ghost,
                    size = TripButtonSize.Small,
                    enabled = input.isNotBlank(),
                    modifier = Modifier.padding(top = TripTheme.spacing.xs),
                )
            }
        }
    }
}

@TripPreviews
@Composable
private fun MembersSectionPreview() = TripPreview {
    MembersSection("Minh", listOf("Lan", "Phúc"), "Lan", MemberNameError.TAKEN, {}, {}, {}, Modifier.padding(TripTheme.spacing.lg))
}
