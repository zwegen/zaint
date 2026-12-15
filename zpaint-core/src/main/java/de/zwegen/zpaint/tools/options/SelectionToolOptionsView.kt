package de.zwegen.zpaint.tools.options

import de.zwegen.zpaint.motif.MotifSelectionTarget
import de.zwegen.zpaint.ui.tools.MotifSettingsPanel

interface SelectionToolOptionsView : ZaintClipboardOptions {
    fun showCutoutConfirmation()
    fun setMotifSettingsListener(listener: (MotifSettingsPanel) -> Unit)
    fun setMotifTarget(target: MotifSelectionTarget)
    fun setShapeChangedListener(listener: (SelectionShape) -> Unit)
}

enum class SelectionShape {
    RECTANGLE,
    CIRCLE,
    FREE,
    MOTIF
}
