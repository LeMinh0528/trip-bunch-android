package com.capybanana.tripbunch.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Makes a small pill tappable while keeping a 48dp touch target. */
internal fun Modifier.clickableTag(onClick: () -> Unit): Modifier =
    heightIn(min = 32.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
