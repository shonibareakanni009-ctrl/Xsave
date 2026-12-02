package com.xsave.app.data

import android.graphics.Bitmap

data class AppEntry(
    val packageName: String,
    val label: String,
    val iconBitmap: Bitmap? = null
)
