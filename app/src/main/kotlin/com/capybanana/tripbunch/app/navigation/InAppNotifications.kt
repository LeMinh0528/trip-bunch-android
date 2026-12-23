package com.capybanana.tripbunch.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.capybanana.tripbunch.core.sync.RemoteEvent
import com.capybanana.tripbunch.designsystem.R
import com.capybanana.tripbunch.designsystem.component.InAppBanner
import com.capybanana.tripbunch.designsystem.component.InAppBannerHost
import com.capybanana.tripbunch.designsystem.component.InAppBannerIcon
import com.capybanana.tripbunch.designsystem.component.MemberAvatar
import com.capybanana.tripbunch.designsystem.format.format
import com.capybanana.tripbunch.designsystem.icon.TripIcons
import com.capybanana.tripbunch.designsystem.theme.TripTheme
import com.capybanana.tripbunch.feature.chat.navigation.ChatDestination
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDetailDestination
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailDestination
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailResults
import com.capybanana.tripbunch.feature.trips.navigation.TripDetailTabs
import kotlinx.coroutines.flow.Flow

/** The banner on screen; [count] > 1 = chat messages of one trip merged into it. */
private data class Shown(val event: RemoteEvent, val count: Int = 1)

/**
 * In-app banners (14-notify) over every screen while signed in: one at a time, a newer one replaces it, another chat
 * message of the same trip merges into its chat banner. No chat banner for the trip whose chat is on screen
 * ([visibleChatTrip]). Events arriving while the app is in the background are dropped.
 */
@Composable
internal fun InAppNotificationHost(
    events: Flow<RemoteEvent>,
    enabled: Boolean,
    visibleChatTrip: String?,
    onOpen: (RemoteEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableStateOf<Shown?>(null) }
    val chatTrip by rememberUpdatedState(visibleChatTrip)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(events, enabled, lifecycle) {
        shown = null
        if (!enabled) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            events.collect { event ->
                if (event is RemoteEvent.ChatMessage && event.tripId == chatTrip) return@collect
                val current = shown
                shown = if (event is RemoteEvent.ChatMessage && current?.event is RemoteEvent.ChatMessage && current.event.tripId == event.tripId) {
                    Shown(event, current.count + 1)
                } else {
                    Shown(event)
                }
            }
        }
    }
    // The chat of the banner's trip opened some other way: the banner is old news.
    LaunchedEffect(visibleChatTrip) {
        if ((shown?.event as? RemoteEvent.ChatMessage)?.tripId == visibleChatTrip) shown = null
    }
    val hasAction = shown?.event.let { it is RemoteEvent.TripEnded || it is RemoteEvent.JoinRequested }
    InAppBannerHost(shown, hasAction = hasAction, onDismiss = { shown = null }, modifier) { banner ->
        val open = {
            shown = null
            onOpen(banner.event)
        }
        BannerFor(banner, open)
    }
}

@Composable
private fun BannerFor(banner: Shown, onClick: () -> Unit) {
    val colors = TripTheme.colors
    val gone = stringResource(R.string.cht_deleted_user)
    val chatLine = stringResource(R.string.ntf_subline, stringResource(R.string.ntf_section_chat), banner.event.tripTitle)
    val expenseLine = stringResource(R.string.ntf_subline, stringResource(R.string.ntf_section_expenses), banner.event.tripTitle)
    val tripLine = stringResource(R.string.ntf_subline_trip, banner.event.tripTitle)
    when (val e = banner.event) {
        is RemoteEvent.ChatMessage -> {
            val name = e.senderName ?: gone
            if (banner.count > 1) {
                InAppBanner(
                    pluralStringResource(R.plurals.ntf_chat_many, banner.count, banner.count), chatLine,
                    stringResource(R.string.ntf_chat_many_body, name, e.text),
                    lead = { InAppBannerIcon(TripIcons.Chat, colors.primaryContainer, colors.onPrimaryContainer) }, onClick = onClick,
                )
            } else {
                InAppBanner(name, chatLine, e.text, lead = { MemberAvatar(name, e.senderMemberId) }, onClick = onClick)
            }
        }
        is RemoteEvent.ExpenseCreated -> InAppBanner(
            stringResource(R.string.ntf_expense_created, e.actorName ?: gone), expenseLine,
            stringResource(R.string.ntf_expense_created_body, e.title, e.amount.format(), e.myShare.format()),
            lead = { InAppBannerIcon(TripIcons.ReceiptTextFilled, colors.primaryContainer, colors.onPrimaryContainer) }, onClick = onClick,
        )
        is RemoteEvent.TripEnded -> InAppBanner(
            stringResource(R.string.ntf_trip_ended, e.ownerName ?: gone), expenseLine,
            run {
                val to = e.oweTo
                when {
                    e.owe.isPositive && to != null -> stringResource(R.string.ntf_trip_ended_owe, to, e.owe.format())
                    e.owe.isPositive -> stringResource(R.string.ntf_trip_ended_owe_total, e.owe.format())
                    e.receive.isPositive -> stringResource(R.string.ntf_trip_ended_receive, e.receive.format())
                    else -> stringResource(R.string.ntf_trip_ended_clear)
                }
            },
            lead = { InAppBannerIcon(TripIcons.FlagFilled, colors.warningContainer, colors.onWarningContainer) }, onClick = onClick,
            actionLabel = stringResource(R.string.ntf_action_view_payments),
        )
        is RemoteEvent.PaidToMe -> InAppBanner(
            stringResource(R.string.ntf_paid, e.fromName ?: gone, e.amount.format()), expenseLine, stringResource(R.string.ntf_paid_body),
            lead = { InAppBannerIcon(TripIcons.PaymentsFilled, colors.successContainer, colors.onSuccessContainer) }, onClick = onClick,
        )
        is RemoteEvent.TripSettled -> InAppBanner(
            stringResource(R.string.ntf_settled), tripLine, stringResource(R.string.ntf_settled_body),
            lead = { InAppBannerIcon(TripIcons.CheckCircleFilled, colors.successContainer, colors.onSuccessContainer) }, onClick = onClick,
        )
        is RemoteEvent.TripArchived -> InAppBanner(
            stringResource(R.string.ntf_archived, e.ownerName ?: gone), tripLine, stringResource(R.string.ntf_archived_body),
            lead = { InAppBannerIcon(TripIcons.ArchiveFilled, colors.surfaceContainerHigh, colors.onSurfaceVariant) }, onClick = onClick,
        )
        is RemoteEvent.JoinRequested -> InAppBanner(
            stringResource(R.string.ntf_join_requested, e.requesterName),
            stringResource(R.string.ntf_subline, stringResource(R.string.ntf_section_members), e.tripTitle),
            e.claimName?.let { stringResource(R.string.ntf_join_requested_claim, it) }
                ?: stringResource(R.string.ntf_join_requested_new, e.newName ?: e.requesterName),
            lead = { InAppBannerIcon(TripIcons.UserPlus, colors.primaryContainer, colors.onPrimaryContainer) }, onClick = onClick,
            actionLabel = stringResource(R.string.ntf_action_view_request),
        )
    }
}

/** Banner tap (14-notify "Destinations"): chat → trip + chat, expense → its detail, money events → Chi phí tab, join request → Thành viên tab. */
internal fun NavHostController.openRemoteEvent(event: RemoteEvent) {
    when (event) {
        is RemoteEvent.ChatMessage -> {
            openTrip(event.tripId, null)
            navigate(ChatDestination(event.tripId))
        }
        is RemoteEvent.ExpenseCreated -> navigate(ExpenseDetailDestination(event.tripId, event.expenseId))
        is RemoteEvent.TripEnded, is RemoteEvent.PaidToMe -> openTrip(event.tripId, TripDetailTabs.EXPENSE)
        is RemoteEvent.TripSettled, is RemoteEvent.TripArchived -> openTrip(event.tripId, null)
        is RemoteEvent.JoinRequested -> openTrip(event.tripId, TripDetailTabs.MEMBERS)
    }
}

/** Already on that trip: switch tab in place (TripDetailResults.SELECT_TAB); otherwise push it. */
private fun NavHostController.openTrip(tripId: String, tab: Int?) {
    val entry = currentBackStackEntry
    if (entry != null && entry.destination.hasRoute<TripDetailDestination>() && entry.toRoute<TripDetailDestination>().tripId == tripId) {
        tab?.let { entry.savedStateHandle[TripDetailResults.SELECT_TAB] = it }
    } else {
        navigate(TripDetailDestination(tripId, tab ?: TripDetailTabs.ITINERARY))
    }
}
