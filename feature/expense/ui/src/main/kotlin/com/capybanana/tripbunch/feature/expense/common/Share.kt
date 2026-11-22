package com.capybanana.tripbunch.feature.expense.common

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Shares the CSV content through the system share sheet.
 * TODO(setup): FileProvider for a real .csv attachment (Data Contracts §8); today the text goes as EXTRA_TEXT.
 */
internal fun Context.shareCsv(fileName: String, content: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        putExtra(Intent.EXTRA_TITLE, fileName)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    startActivity(Intent.createChooser(send, fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

internal fun Context.openUrl(url: String) {
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
