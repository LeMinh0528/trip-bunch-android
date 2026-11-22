package com.capybanana.tripbunch.core.model

/** Error codes from BACKEND_CONTRACTS §1.1 plus client-side transport failures. UI branches on [code], never on message. */
enum class ErrorCode {
    UNAUTHENTICATED,
    FORBIDDEN_ROLE,
    NOT_FOUND,
    VALIDATION_FAILED,
    VERSION_CONFLICT,
    TRIP_LOCKED,
    INVALID_TRANSITION,
    JOIN_LINK_INVALID,
    MEMBER_HAS_BALANCE,
    SPLIT_SUM_MISMATCH,
    PLACEHOLDER_TAKEN,
    IDENTITY_IN_USE,
    UPGRADE_REQUIRED,
    RATE_LIMITED,

    /** No connectivity or connection dropped mid-request (E3 network). */
    NETWORK,

    /** 5xx or unexpected response (E3 server). */
    SERVER,
}

class AppException(
    val code: ErrorCode,
    override val message: String = code.name,
    val details: Map<String, String> = emptyMap(),
) : Exception(message)
