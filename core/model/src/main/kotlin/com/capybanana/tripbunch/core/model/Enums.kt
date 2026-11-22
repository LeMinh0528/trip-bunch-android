package com.capybanana.tripbunch.core.model

/** Trip lifecycle (Domain Requirements §2.2). Archive is an independent flag, not a status. */
enum class TripStatus { PLANNING, ONGOING, SETTLING, SETTLED }

/** Placeholder = participant row without a user (Data Contracts §1.4). */
enum class MemberRole { OWNER, PARTICIPANT }

/** Per-entity sync badge (FR-SYNC-05). Conflicts auto-resolve to the latest version, so no CONFLICT state. */
enum class SyncStatus { SYNCED, PENDING, REJECTED }

/** Why the server rejected an offline change (err_reject_reason_*). */
enum class RejectReason { TRIP_LOCKED, ARCHIVED, FORBIDDEN, VALIDATION, NOT_MEMBER }

enum class ThemePreference { SYSTEM, LIGHT, DARK }
