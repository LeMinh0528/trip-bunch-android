package com.capybanana.tripbunch.feature.members.list

import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.model.JoinRequestId
import com.capybanana.tripbunch.core.model.MemberId
import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.designsystem.text.UiText
import kotlinx.datetime.Instant

internal data class MemberItem(
    val id: MemberId,
    val name: String,
    val role: MemberRole,
    val isPlaceholder: Boolean,
    val isClaimed: Boolean,
    val isMe: Boolean,
    /** Menu entries available to me on this row (empty = no menu). */
    val actions: List<MemberAction>,
)

internal enum class MemberAction { RENAME, NICKNAME, MERGE, UNASSIGN, REMOVE }

internal data class RequestItem(
    val id: JoinRequestId,
    val requesterName: String,
    /** "Lan" (claimed placeholder) or "Tên mới: Khoa" source. */
    val claimName: String?,
    val newName: String?,
    val createdAt: Instant,
)

/** Overlays owned by the screen (sheets / dialogs are not routes, CODING_RULES §7.3). */
internal sealed interface MembersOverlay {
    data class Actions(val member: MemberItem) : MembersOverlay

    /** Add (member == null) or rename / nickname a member. */
    data class NameInput(val member: MemberItem?, val error: UiText? = null) : MembersOverlay
    data class ConfirmRemove(val member: MemberItem) : MembersOverlay
    data class ConfirmUnassign(val member: MemberItem) : MembersOverlay
    data class PickMergeTarget(val placeholder: MemberItem, val targets: List<MemberItem>) : MembersOverlay
}

internal data class MembersUiState(
    val isLoading: Boolean = true,
    val tripTitle: String = "",
    val baseCurrency: CurrencyCode = CurrencyCode.VND,
    val joinUrl: String? = null,
    val isOwner: Boolean = false,
    val isArchived: Boolean = false,
    val isOnline: Boolean = true,
    val members: List<MemberItem> = emptyList(),
    /** Newest first; null when not Owner or offline (entry card hidden). */
    val requests: List<RequestItem>? = null,
    /** Full-screen "Chờ duyệt" sheet open (SCR-015 FR-22). */
    val showPending: Boolean = false,
    val busyRequestIds: Set<JoinRequestId> = emptySet(),
    val overlay: MembersOverlay? = null,
) {
    /** Writes need network and a non-archived trip (FR-MEM-18, FR-SYNC-07). */
    val canWrite: Boolean get() = isOnline && !isArchived

    /** "Mới tạo, chưa có ai" (SRS-SCR-015-FR-16). */
    val isAlone: Boolean get() = isOwner && members.size == 1 && requests.isNullOrEmpty()
}

internal sealed interface MembersIntent {
    data object Invite : MembersIntent
    data object CopyLink : MembersIntent
    data object ShareLink : MembersIntent
    data object OpenPending : MembersIntent
    data object ClosePending : MembersIntent
    data class Approve(val request: RequestItem) : MembersIntent
    data class Reject(val request: RequestItem) : MembersIntent
    data object AddPlaceholder : MembersIntent
    data class OpenActions(val member: MemberItem) : MembersIntent
    data class ChooseAction(val member: MemberItem, val action: MemberAction) : MembersIntent

    /** Add a placeholder ([member] == null), rename a placeholder or set my nickname. Also the E3 retry. */
    data class SaveName(val member: MemberItem?, val name: String) : MembersIntent
    data class Remove(val member: MemberItem) : MembersIntent
    data class Unassign(val member: MemberItem) : MembersIntent
    data class Merge(val placeholder: MemberItem, val into: MemberItem) : MembersIntent
    data class ViewBalance(val member: MemberItem) : MembersIntent
    data object DismissOverlay : MembersIntent
}

internal sealed interface MembersUiEffect {
    data class Snackbar(val message: UiText, val retry: MembersIntent? = null) : MembersUiEffect

    /**
     * E4 refused by a trip rule (wireframe `.snack.rule`, scale glyph): [title] + why, ✕. With [action] the bar
     * stays until tapped / closed and [onAction] is the way out; without, it hides after 10 s.
     */
    data class Rule(val title: UiText, val message: UiText, val action: UiText? = null, val onAction: MembersIntent? = null) : MembersUiEffect
    data class CopyToClipboard(val url: String) : MembersUiEffect
    data class Share(val tripTitle: String, val url: String) : MembersUiEffect
    data object OpenInvite : MembersUiEffect
    data class OpenBalance(val memberId: MemberId) : MembersUiEffect
}
