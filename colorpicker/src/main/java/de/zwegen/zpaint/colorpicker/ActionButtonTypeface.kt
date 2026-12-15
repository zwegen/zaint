package de.zwegen.zpaint.colorpicker

import android.graphics.Typeface
import android.os.Build

val actionButtonTypeface: Typeface by lazy {
    val condensed = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        Typeface.create(condensed, 600, false)
    } else {
        Typeface.create(condensed, Typeface.BOLD)
    }
}
