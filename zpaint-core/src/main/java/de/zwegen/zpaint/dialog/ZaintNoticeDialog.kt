package de.zwegen.zpaint.dialog

import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment
import de.zwegen.zpaint.R

/** Read-only notices keep the standard scrollable message but close from the title row. */
internal fun AppCompatDialogFragment.createNoticeDialog(
    @StringRes title: Int,
    @StringRes message: Int,
    warning: Boolean = false
): AlertDialog {
    val builder = AlertDialog.Builder(requireContext(), R.style.ZPaintAlertDialog)
    val header = LayoutInflater.from(builder.context).inflate(R.layout.zaint_notice_header, null)
    header.findViewById<TextView>(R.id.zaint_notice_title).setText(title)
    if (warning) header.findViewById<View>(R.id.zaint_notice_warning).visibility = View.VISIBLE
    header.findViewById<View>(R.id.zaint_notice_close).setOnClickListener { dismiss() }
    return builder.setCustomTitle(header).setMessage(message).create()
}
