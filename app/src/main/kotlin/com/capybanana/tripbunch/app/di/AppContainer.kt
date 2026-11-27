package com.capybanana.tripbunch.app.di

import android.content.Context
import com.capybanana.tripbunch.app.BuildConfig
import com.capybanana.tripbunch.core.model.CurrencyCode
import com.capybanana.tripbunch.core.sync.DiscardPendingChangeUseCase
import com.capybanana.tripbunch.core.sync.syncRepository
import com.capybanana.tripbunch.expense.data.expenseRepository
import com.capybanana.tripbunch.expense.domain.DeleteExpenseUseCase
import com.capybanana.tripbunch.expense.domain.ObserveExpenseFeedUseCase
import com.capybanana.tripbunch.expense.domain.PreviewSplitUseCase
import com.capybanana.tripbunch.expense.domain.SaveExpenseUseCase
import com.capybanana.tripbunch.feature.auth.navigation.AuthDeps
import com.capybanana.tripbunch.feature.expense.navigation.ExpenseDeps
import com.capybanana.tripbunch.feature.history.navigation.HistoryDeps
import com.capybanana.tripbunch.feature.itinerary.navigation.ItineraryDeps
import com.capybanana.tripbunch.feature.members.navigation.MembersDeps
import com.capybanana.tripbunch.feature.settings.navigation.SettingsDeps
import com.capybanana.tripbunch.feature.stats.navigation.StatsDeps
import com.capybanana.tripbunch.feature.sync.navigation.SyncDeps
import com.capybanana.tripbunch.feature.trips.navigation.TripsDeps
import com.capybanana.tripbunch.feature.update.navigation.UpdateDeps
import com.capybanana.tripbunch.history.data.historyRepository
import com.capybanana.tripbunch.history.domain.LoadHistoryPageUseCase
import com.capybanana.tripbunch.itinerary.data.itineraryRepository
import com.capybanana.tripbunch.itinerary.domain.AddTripDayUseCase
import com.capybanana.tripbunch.itinerary.domain.CreatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.DeletePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.MovePlacesUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveItineraryUseCase
import com.capybanana.tripbunch.itinerary.domain.ObservePlannedBudgetUseCase
import com.capybanana.tripbunch.itinerary.domain.ObserveWishlistUseCase
import com.capybanana.tripbunch.itinerary.domain.TogglePlaceVoteUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdatePlaceUseCase
import com.capybanana.tripbunch.itinerary.domain.UpdateTripDayUseCase
import com.capybanana.tripbunch.settlement.data.settlementRepository
import com.capybanana.tripbunch.settlement.domain.BuildExpenseCsvUseCase
import com.capybanana.tripbunch.settlement.domain.GenerateTripReportUseCase
import com.capybanana.tripbunch.settlement.domain.MarkSettlementPaidUseCase
import com.capybanana.tripbunch.settlement.domain.ObserveBalanceBreakdownUseCase
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.settlement.domain.UnmarkSettlementPaidUseCase
import com.capybanana.tripbunch.trip.data.tripData
import com.capybanana.tripbunch.trip.domain.AddPlaceholderUseCase
import com.capybanana.tripbunch.trip.domain.ApproveJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.ArchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.CancelJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.CreateTripUseCase
import com.capybanana.tripbunch.trip.domain.DeleteTripUseCase
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.trip.domain.LeaveTripUseCase
import com.capybanana.tripbunch.trip.domain.MergePlaceholderUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripListUseCase
import com.capybanana.tripbunch.trip.domain.RejectJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.RemoveMemberUseCase
import com.capybanana.tripbunch.trip.domain.RenameMemberUseCase
import com.capybanana.tripbunch.trip.domain.ReopenTripUseCase
import com.capybanana.tripbunch.trip.domain.SendJoinRequestUseCase
import com.capybanana.tripbunch.trip.domain.SetTripFavoriteUseCase
import com.capybanana.tripbunch.trip.domain.StartTripUseCase
import com.capybanana.tripbunch.trip.domain.TransferOwnerUseCase
import com.capybanana.tripbunch.trip.domain.UnarchiveTripUseCase
import com.capybanana.tripbunch.trip.domain.UnassignMemberUseCase
import com.capybanana.tripbunch.trip.domain.UpdateFxRateUseCase
import com.capybanana.tripbunch.trip.domain.UpdateTripUseCase
import com.capybanana.tripbunch.trip.domain.TripRepository
import com.capybanana.tripbunch.trip.domain.model.TripDraft
import com.capybanana.tripbunch.core.model.TripId
import com.capybanana.tripbunch.user.data.appPreferencesRepository
import com.capybanana.tripbunch.user.data.userRepository
import com.capybanana.tripbunch.user.domain.DeleteAccountUseCase
import com.capybanana.tripbunch.user.domain.LogoutUseCase
import com.capybanana.tripbunch.user.domain.RequestDataExportUseCase
import com.capybanana.tripbunch.user.domain.SetThemeUseCase
import com.capybanana.tripbunch.user.domain.SignInAsGuestUseCase
import com.capybanana.tripbunch.user.domain.SignInWithGoogleUseCase
import com.capybanana.tripbunch.user.domain.UpdateDefaultCurrencyUseCase
import com.capybanana.tripbunch.user.domain.UpdateDisplayNameUseCase
import com.capybanana.tripbunch.user.domain.UpdateLanguageUseCase
import com.capybanana.tripbunch.user.domain.UpgradeGuestUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/**
 * Hand-written DI (ADR-014 §2.4): data builders → use cases → feature deps.
 * ponytail: one flat container; move to Hilt / per-feature containers when this graph gets hard to read.
 * TODO(api): swap the in-memory data builders for Room + generated OpenAPI client (:core:database, :core:network).
 */
class AppContainer(context: Context, scope: CoroutineScope, val environment: AppEnvironment) {
    private val clock: Clock = Clock.System
    val inviteLinks = InviteLinkParser(environment.webBaseUrl)
    private val connectivity = connectivityFlow(context.applicationContext, scope)

    // Data (in-memory placeholders).
    val userRepository = userRepository(clock)
    val preferences = appPreferencesRepository()
    private val trip = tripData(inviteLinks, clock, debugSamples = BuildConfig.DEBUG)
    // TODO(api): the server moves places off dropped days itself and returns them in updateTrip's `moved_to_wishlist`.
    private val tripRepository: TripRepository = object : TripRepository by trip.trips {
        override suspend fun updateTrip(tripId: TripId, draft: TripDraft): List<String> =
            trip.trips.updateTrip(tripId, draft) + itineraryRepository.applyDateChange(tripId)
    }
    private val memberRepository = trip.members
    private val joinRepository = trip.join
    private val itineraryRepository = itineraryRepository(tripRepository, clock)
    private val expenseRepository = expenseRepository(clock, debugSamples = BuildConfig.DEBUG)
    private val settlementRepository = settlementRepository(clock)
    private val historyRepository = historyRepository(clock)
    private val syncRepository = syncRepository(clock)

    // Shared use cases.
    private val observeTripMoney = ObserveTripMoneyUseCase(tripRepository, memberRepository, expenseRepository, settlementRepository)
    private val previewSplit = PreviewSplitUseCase()
    private val endTrip = EndTripUseCase(tripRepository)

    val authDeps = AuthDeps(
        signInAsGuest = SignInAsGuestUseCase(userRepository),
        signInWithGoogle = SignInWithGoogleUseCase(userRepository),
        upgradeGuest = UpgradeGuestUseCase(userRepository),
        userRepository = userRepository,
        connectivity = connectivity,
    )

    val updateDeps = UpdateDeps(appVersion = BuildConfig.VERSION_NAME, packageName = BuildConfig.APPLICATION_ID)

    val settingsDeps = SettingsDeps(
        userRepository = userRepository,
        preferences = preferences,
        syncRepository = syncRepository,
        updateDisplayName = UpdateDisplayNameUseCase(userRepository),
        updateLanguage = UpdateLanguageUseCase(userRepository),
        updateDefaultCurrency = UpdateDefaultCurrencyUseCase(userRepository),
        setTheme = SetThemeUseCase(preferences),
        logout = LogoutUseCase(userRepository),
        deleteAccount = DeleteAccountUseCase(userRepository),
        requestDataExport = RequestDataExportUseCase(userRepository),
        connectivity = connectivity,
        appVersion = BuildConfig.VERSION_NAME,
        buildNumber = BuildConfig.VERSION_CODE.toString(),
        supportEmail = SUPPORT_EMAIL,
    )

    val tripsDeps = TripsDeps(
        tripRepository = tripRepository,
        memberRepository = memberRepository,
        userRepository = userRepository,
        syncRepository = syncRepository,
        observeTripList = ObserveTripListUseCase(tripRepository, clock),
        createTrip = CreateTripUseCase(tripRepository),
        updateTrip = UpdateTripUseCase(tripRepository),
        previewDateChange = itineraryRepository::previewDateChange,
        deleteTrip = DeleteTripUseCase(tripRepository),
        setFavorite = SetTripFavoriteUseCase(tripRepository),
        startTrip = StartTripUseCase(tripRepository),
        endTrip = endTrip,
        reopenTrip = ReopenTripUseCase(tripRepository),
        archiveTrip = ArchiveTripUseCase(tripRepository),
        unarchiveTrip = UnarchiveTripUseCase(tripRepository),
        leaveTrip = LeaveTripUseCase(tripRepository),
        transferOwner = TransferOwnerUseCase(tripRepository),
        updateFxRate = UpdateFxRateUseCase(tripRepository),
        observeTripMoney = observeTripMoney,
        connectivity = connectivity,
        clock = clock,
    )

    val itineraryDeps = ItineraryDeps(
        tripRepository = tripRepository,
        memberRepository = memberRepository,
        itineraryRepository = itineraryRepository,
        observeItinerary = ObserveItineraryUseCase(itineraryRepository, tripRepository, memberRepository, clock),
        observeWishlist = ObserveWishlistUseCase(itineraryRepository, tripRepository),
        createPlace = CreatePlaceUseCase(itineraryRepository),
        updatePlace = UpdatePlaceUseCase(itineraryRepository),
        deletePlace = DeletePlaceUseCase(itineraryRepository),
        toggleVote = TogglePlaceVoteUseCase(itineraryRepository),
        movePlaces = MovePlacesUseCase(itineraryRepository),
        addTripDay = AddTripDayUseCase(itineraryRepository),
        updateTripDay = UpdateTripDayUseCase(itineraryRepository),
        connectivity = connectivity,
        clock = clock,
    )

    val expenseDeps = ExpenseDeps(
        tripRepository = tripRepository,
        memberRepository = memberRepository,
        expenseRepository = expenseRepository,
        syncRepository = syncRepository,
        observeTripMoney = observeTripMoney,
        observePlannedBudget = ObservePlannedBudgetUseCase(itineraryRepository, tripRepository, memberRepository),
        observeExpenseFeed = ObserveExpenseFeedUseCase(expenseRepository),
        previewSplit = previewSplit,
        saveExpense = SaveExpenseUseCase(expenseRepository, previewSplit),
        deleteExpense = DeleteExpenseUseCase(expenseRepository),
        observeBalanceBreakdown = ObserveBalanceBreakdownUseCase(tripRepository, memberRepository, expenseRepository, settlementRepository),
        markSettlementPaid = MarkSettlementPaidUseCase(settlementRepository),
        unmarkSettlementPaid = UnmarkSettlementPaidUseCase(settlementRepository),
        generateTripReport = GenerateTripReportUseCase(settlementRepository),
        buildExpenseCsv = BuildExpenseCsvUseCase(observeTripMoney, expenseRepository),
        endTrip = endTrip,
        connectivity = connectivity,
        clock = clock,
    )

    val membersDeps = MembersDeps(
        tripRepository = tripRepository,
        memberRepository = memberRepository,
        joinRepository = joinRepository,
        userRepository = userRepository,
        addPlaceholder = AddPlaceholderUseCase(memberRepository),
        renameMember = RenameMemberUseCase(memberRepository),
        removeMember = RemoveMemberUseCase(memberRepository),
        mergePlaceholder = MergePlaceholderUseCase(memberRepository),
        unassignMember = UnassignMemberUseCase(memberRepository),
        approveJoinRequest = ApproveJoinRequestUseCase(memberRepository),
        rejectJoinRequest = RejectJoinRequestUseCase(memberRepository),
        sendJoinRequest = SendJoinRequestUseCase(joinRepository),
        cancelJoinRequest = CancelJoinRequestUseCase(joinRepository),
        connectivity = connectivity,
        inviteLinks = inviteLinks,
    )

    val historyDeps = HistoryDeps(
        tripRepository = tripRepository,
        memberRepository = memberRepository,
        loadHistoryPage = LoadHistoryPageUseCase(historyRepository),
        connectivity = connectivity,
    )

    val statsDeps = StatsDeps(
        expenseRepository = expenseRepository,
        connectivity = connectivity,
        clock = clock,
        defaultCurrency = userRepository.observeCurrentUser().map { it?.defaultCurrency ?: CurrencyCode.VND },
    )

    val syncDeps = SyncDeps(
        syncRepository = syncRepository,
        tripRepository = tripRepository,
        discardPendingChange = DiscardPendingChangeUseCase(syncRepository),
        connectivity = connectivity,
    )

    private companion object {
        const val SUPPORT_EMAIL = "capybanana.dev@gmail.com"
    }
}
