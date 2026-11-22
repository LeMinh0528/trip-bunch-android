package com.capybanana.tripbunch.core.sync

/** "Huỷ" on a rejected/pending change in SCR-025 (always confirmed by the UI first). */
class DiscardPendingChangeUseCase(private val repository: SyncRepository) {
    suspend operator fun invoke(opId: String) = repository.discard(opId)
}

/** Re-send a rejected change after "Sửa" saved a corrected draft. */
class ResendPendingChangeUseCase(private val repository: SyncRepository) {
    suspend operator fun invoke(opId: String) = repository.resend(opId)
}
