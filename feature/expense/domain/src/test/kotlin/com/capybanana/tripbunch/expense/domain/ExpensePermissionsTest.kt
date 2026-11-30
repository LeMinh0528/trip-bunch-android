package com.capybanana.tripbunch.expense.domain

import com.capybanana.tripbunch.core.model.MemberRole
import com.capybanana.tripbunch.core.model.TripStatus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExpensePermissionsTest {
    @Test
    fun creatorEditsOwnExpense() {
        val trip = trip()
        assertTrue(ExpensePermissions.of(trip).canEdit(expense(ME), trip, listOf(member(ME), member(OTHER))))
        assertFalse(ExpensePermissions.of(trip).canEdit(expense(OTHER), trip, listOf(member(ME), member(OTHER))))
    }

    @Test
    fun ownerTakesOverOnceCreatorLeft() {
        val trip = trip(role = MemberRole.OWNER)
        assertFalse(ExpensePermissions.of(trip).canEdit(expense(OTHER), trip, listOf(member(ME), member(OTHER))))
        assertTrue(ExpensePermissions.of(trip).canEdit(expense(OTHER), trip, listOf(member(ME), member(OTHER, left = true))))
    }

    @Test
    fun lockedTripAllowsNothing() {
        val trip = trip(status = TripStatus.SETTLING)
        assertFalse(ExpensePermissions.of(trip).canAddExpense)
        assertFalse(ExpensePermissions.of(trip).canEdit(expense(ME), trip, listOf(member(ME))))
    }
}
