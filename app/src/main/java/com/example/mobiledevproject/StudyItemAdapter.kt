package com.example.mobiledevproject

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class StudyItemAdapter(
    private var items: List<StudyItemResponse>,
    private val onItemClick: (StudyItemResponse) -> Unit,
    private val onItemLongClick: (StudyItemResponse) -> Unit // Added long click hook
) : RecyclerView.Adapter<StudyItemAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.itemTitle)
        val subtitle: TextView = view.findViewById(R.id.itemSubtitle)
        val tag: TextView = view.findViewById(R.id.itemTypeTag)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_study, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.title.text = item.title
        holder.subtitle.text = item.subtitle
        holder.tag.text = item.item_type

        holder.itemView.setOnClickListener { onItemClick(item) }

        // Triggers deletion warning dialog
        holder.itemView.setOnLongClickListener {
            onItemLongClick(item)
            true
        }
    }

    override fun getItemCount() = items.size

    fun updateData(newItems: List<StudyItemResponse>) {
        this.items = newItems
        notifyDataSetChanged()
    }
}