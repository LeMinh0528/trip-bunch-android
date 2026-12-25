package com.capybanana.tripbunch.app.di

import android.content.Context
import com.capybanana.tripbunch.app.BuildConfig
import com.capybanana.tripbunch.core.database.appDatabase
import com.capybanana.tripbunch.core.network.Network
import com.capybanana.tripbunch.core.sync.Realtime
import com.capybanana.tripbunch.core.sync.SyncEngine
import com.capybanana.tripbunch.core.sync.syncRepository
import com.capybanana.tripbunch.chat.data.chatRepository
import com.capybanana.tripbunch.expense.data.expenseRepository
import com.capybanana.tripbunch.expense.domain.PreviewSplitUseCase
import com.capybanana.tripbunch.trip.domain.ObserveTripMembersUseCase
import com.capybanana.tripbunch.history.data.historyRepository
import com.capybanana.tripbunch.itinerary.data.itineraryRepository
import com.capybanana.tripbunch.prep.data.prepRepository
import com.capybanana.tripbunch.settlement.data.settlementRepository
import com.capybanana.tripbunch.settlement.domain.ObserveTripMoneyUseCase
import com.capybanana.tripbunch.trip.data.tripData
import com.capybanana.tripbunch.trip.domain.EndTripUseCase
import com.capybanana.tripbunch.trip.domain.InviteLinkParser
import com.capybanana.tripbunch.user.data.appPreferencesRepository
import com.capybanana.tripbunch.user.data.userRepository
import com.capybanana.tripbunch.feature.itinerary.map.PlaceGeocoder
import com.capybanana.tripbunch.itinerary.domain.RetryPendingGeocodesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/**
 * Hand-written DI (ADR-014 §2.4), layer 1: data builders + use cases shared across features.
 * Every domain's data builder runs on Room (:core:database) + the generated OpenAPI client (:core:network).
 */
internal class AppData(context: Context, scope: CoroutineScope, val environment: AppEnvironment) {
    val clock: Clock = Clock.System
    val inviteLinks = InviteLinkParser(environment.webBaseUrl)
    val connectivity = connectivityFlow(context.applicationContext, scope)

    /** Generated OpenAPI client + Keystore-encrypted session (:core:network). */
    val network = Network(context.applicationContext, environment.apiBaseUrl, BuildConfig.VERSION_NAME)

    // Data: every domain over the network; trips, itinerary, expenses, settlements mirrored in Room.
    val userRepository = userRepository(network, clock)
    val preferences = appPreferencesRepository(context, network.upgradeRequired)
    /** Room mirror + outbox (:core:database) and the engine that syncs them (:core:sync, MOBILE §2.1). */
    private val database = appDatabase(context)
    val syncEngine = SyncEngine(context, database, network, scope, clock)

    private val trip = tripData(network, database, syncEngine, clock)
    val tripRepository = trip.trips
    val memberRepository = trip.members
    val joinRepository = trip.join
    val itineraryRepository = itineraryRepository(network, database, syncEngine, clock)
    val expenseRepository = expenseRepository(network, database, syncEngine, clock)
    val settlementRepository = settlementRepository(network, database, syncEngine)
    val historyRepository = historyRepository(network, database)
    val chatRepository = chatRepository(context, network, database, syncEngine, clock)
    val prepRepository = prepRepository(network, database, syncEngine, clock)
    val syncRepository = syncRepository(syncEngine)
    /** `/v1/ws` while foreground + signed in (FR-SYNC-07); :app reports the foreground state. */
    val realtime = Realtime(database, network, syncEngine, scope)
    /** Places saved offline without a point (SCR-007): geocoded on this device once online, then synced as an edit. */
    private val retryGeocodes = RetryPendingGeocodesUseCase(itineraryRepository, PlaceGeocoder(context)::locate)

    init {
        syncEngine.start()
        realtime.start()
        // Network back → sync (MOBILE §2.1 triggers); foreground and the periodic worker are wired in TripBunchApplication.
        scope.launch { connectivity.drop(1).filter { it }.collect { syncEngine.requestSync() } }
        // Every time the device is online (app start included): best effort, a failure waits for the next time.
        scope.launch {
            connectivity.filter { it }.collect {
                try {
                    retryGeocodes()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Unit
                }
            }
        }
    }

    // Use cases shared by several features (one instance each).
    val observeTripMoney = ObserveTripMoneyUseCase(tripRepository, memberRepository, expenseRepository, settlementRepository)
    val previewSplit = PreviewSplitUseCase()
    val endTrip = EndTripUseCase(tripRepository)
    val observeTripMembers = ObserveTripMembersUseCase(tripRepository, memberRepository)
}
