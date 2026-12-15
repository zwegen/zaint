package de.zwegen.zpaint.dialog

import android.app.Dialog
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDialogFragment

/** Shared Zaint dialog for a short explanation of an image export format. */
abstract class ImageFormatInfoDialog : AppCompatDialogFragment() {
    @get:StringRes
    protected abstract val titleResource: Int

    @get:StringRes
    protected abstract val messageResource: Int

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        createNoticeDialog(titleResource, messageResource)
}
