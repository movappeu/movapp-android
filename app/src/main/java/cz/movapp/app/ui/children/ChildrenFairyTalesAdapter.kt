package cz.movapp.app.ui.children

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import cz.movapp.app.R
import cz.movapp.app.data.LanguagePair
import cz.movapp.app.data.MetaFairyTale
import cz.movapp.app.databinding.FairyTaleItemBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ChildrenFairyTalesAdapter(
    dataset: List<MetaFairyTale>,
    private val langPair: LanguagePair,
    private val scope: CoroutineScope,
    private val cover: suspend (String) -> Bitmap?,
    private val onItemClicked: (String) -> Unit,
) : RecyclerView.Adapter<ChildrenFairyTalesAdapter.ItemViewHolder>() {
    private val supportedDataset = dataset.filter {
        langPair.from.langCode in it.supportedLanguages && langPair.to.langCode in it.supportedLanguages
    }

    class ItemViewHolder(val binding: FairyTaleItemBinding) : RecyclerView.ViewHolder(binding.root) {
        var imageJob: Job? = null
    }

    override fun onViewRecycled(holder: ItemViewHolder) {
        holder.imageJob?.cancel()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        return ItemViewHolder(FairyTaleItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun getItemCount(): Int {
        return supportedDataset.size
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item = supportedDataset[position]
        val context = holder.binding.root.context

        holder.binding.apply {
            holder.imageJob?.cancel()
            fairyTaleImage.setImageDrawable(null)
            holder.imageJob = scope.launch {
                // Match the target density of the original Drawable.createFromStream covers.
                fairyTaleImage.setImageDrawable(cover(item.slug)?.let { BitmapDrawable(null, it) })
            }

            fairyTaleNameFrom.text = item.title.getValue(langPair.to.langCode)
            fairyTaleNameTo.text = item.title.getValue(langPair.from.langCode)
            fairyTaleTime.text = "${item.duration} ${context.resources.getString(R.string.fairy_tales_minutes)}"

            fairyTaleOrigin.setImageResource(
                when(item.origin) {
                    "UA" -> R.drawable.ua
                    "CZ" -> R.drawable.cz
                    "SK" -> R.drawable.sk
                    else -> R.drawable.ua
                }
            )
        }

        holder.itemView.setOnClickListener{
            onItemClicked(item.slug)
        }
    }
}