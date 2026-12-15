package de.zwegen.zpaint.ui.tools

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import de.zwegen.zpaint.R
import de.zwegen.zpaint.tools.GoogleFontRepository
import de.zwegen.zpaint.tools.TextFont

/** Zaint's picker for built-in and locally installed fonts. */
class ZaintFontPickerAdapter(
    private val context: Context,
    initialFonts: List<TextFont>,
    private val onFontSelected: (TextFont) -> Unit,
    private val onSearchRequested: () -> Unit,
    private val onCustomFontHeld: (TextFont) -> Unit
) : RecyclerView.Adapter<ZaintFontPickerAdapter.FontViewHolder>() {
    private val inflater = LayoutInflater.from(context)
    private var fonts = initialFonts
    private var selectedPosition = 0
    private var previewTypefaces = fonts.map(::typefaceFor)

    // Keep search-specific chip spacing out of recycled font previews.
    override fun getItemViewType(position: Int): Int = if (position == fonts.size) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FontViewHolder =
        FontViewHolder(inflater.inflate(R.layout.zpaint_item_font, parent, false))

    override fun onBindViewHolder(holder: FontViewHolder, position: Int) {
        if (position == fonts.size) {
            holder.bindSearchAction()
        } else {
            holder.bindFont(fonts[position], previewTypefaces[position], position == selectedPosition)
        }
    }

    override fun getItemCount(): Int = fonts.size + 1

    fun select(font: TextFont) {
        selectPosition(fonts.indexOfFirst { it.id == font.id }.coerceAtLeast(0))
    }

    @SuppressLint("NotifyDataSetChanged")
    fun replaceFonts(updatedFonts: List<TextFont>, selectedFont: TextFont) {
        fonts = updatedFonts
        previewTypefaces = fonts.map(::typefaceFor)
        selectedPosition = fonts.indexOfFirst { it.id == selectedFont.id }.coerceAtLeast(0)
        notifyDataSetChanged()
    }

    private fun selectPosition(position: Int) {
        if (position !in fonts.indices) return
        val previous = selectedPosition
        selectedPosition = position
        notifyItemChanged(previous)
        notifyItemChanged(selectedPosition)
    }

    private fun typefaceFor(font: TextFont): Typeface =
        font.builtInFont?.resourceFor(isBold = false, isItalic = false)?.let {
            ResourcesCompat.getFont(context, it)
        } ?: if (font.isCustom) {
            GoogleFontRepository.typefaceFor(context, font, Typeface.NORMAL)
        } else {
            Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

    inner class FontViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val chip: ZaintFontChip = itemView.findViewById(R.id.zpaint_font_type)

        fun bindFont(font: TextFont, typeface: Typeface, selected: Boolean) {
            val fullLabel = font.builtInFont?.let { context.getString(it.label) }
                ?: font.displayName.orEmpty().trim()
            chip.isChecked = selected
            chip.isChipIconVisible = false
            chip.isCheckedIconVisible = false
            chip.chipIcon = null
            chip.showPreview(fullLabel, typeface)
            chip.setOnClickListener {
                val position = layoutPosition
                if (position in fonts.indices) {
                    selectPosition(position)
                    onFontSelected(font)
                }
            }
            chip.setOnLongClickListener {
                if (font.isCustom) {
                    onCustomFontHeld(font)
                    true
                } else {
                    false
                }
            }
        }

        fun bindSearchAction() {
            chip.text = ""
            chip.contentDescription = context.getString(R.string.text_tool_dialog_font_search)
            chip.isChecked = false
            chip.isChipIconVisible = true
            chip.isCheckedIconVisible = false
            chip.chipIcon = ResourcesCompat.getDrawable(context.resources, R.drawable.ic_zpaint_search, context.theme)
            // ic_zpaint_search paints x=3..20.6 in its 24dp viewport. Keep 16dp to the ink.
            val density = chip.resources.displayMetrics.density
            chip.chipStartPadding = (16f - 3f) * density
            chip.chipEndPadding = (16f - 3.4f) * density
            chip.setOnClickListener { onSearchRequested() }
            chip.setOnLongClickListener(null)
        }
    }
}
