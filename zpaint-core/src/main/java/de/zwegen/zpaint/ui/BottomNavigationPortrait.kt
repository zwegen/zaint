package de.zwegen.zpaint.ui

import android.view.View
import android.widget.ImageView
import com.google.android.material.bottomnavigation.BottomNavigationView
import de.zwegen.zpaint.R
import de.zwegen.zpaint.contract.ZaintEditorContracts.BottomNavigationAppearance
import de.zwegen.zpaint.tools.ZaintToolKind

/** Displays the selected drawing tool in the portrait bottom navigation. */
class BottomNavigationPortrait(private val navigation: BottomNavigationView) : BottomNavigationAppearance {
    override fun showCurrentTool(toolType: ZaintToolKind) {
        val currentToolItem = navigation.menu.findItem(R.id.action_current_tool)
        currentToolItem.setIcon(toolType.drawableResource)
        currentToolItem.setTitle(toolType.nameResource)
        if (toolType.hasMulticolorIcon()) {
            // Material tints its own copy of the icon, hiding the original colors.
            navigation.findViewById<View>(R.id.action_current_tool)
                ?.findViewById<ImageView>(com.google.android.material.R.id.navigation_bar_item_icon_view)
                ?.drawable?.mutate()?.setTintList(null)
        }
    }

    private fun ZaintToolKind.hasMulticolorIcon(): Boolean = when (this) {
        ZaintToolKind.PIPETTE, ZaintToolKind.ERASER, ZaintToolKind.FILL,
        ZaintToolKind.SMUDGE, ZaintToolKind.REPLACE, ZaintToolKind.WARP,
        ZaintToolKind.FILTER_MEDIAN,
        ZaintToolKind.FILTER_SATURATION, ZaintToolKind.FILTER_HUE, ZaintToolKind.FILTER_VIBRANCE,
        ZaintToolKind.FILTER_SEPIA, ZaintToolKind.FILTER_TEMPERATURE, ZaintToolKind.FILTER_SPLASH -> true
        else -> false
    }
}
