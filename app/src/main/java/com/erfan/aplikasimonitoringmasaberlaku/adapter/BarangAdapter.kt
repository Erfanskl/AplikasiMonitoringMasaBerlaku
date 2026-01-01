package com.erfan.aplikasimonitoringmasaberlaku.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.erfan.aplikasimonitoringmasaberlaku.data.BarangEntity
import com.erfan.aplikasimonitoringmasaberlaku.databinding.ItemBarangBinding
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class BarangAdapter(
    private var listBarang: List<BarangEntity>,
    private val onItemClick: (BarangEntity) -> Unit,
    private val onItemLongClick: (BarangEntity) -> Unit
) : RecyclerView.Adapter<BarangAdapter.BarangViewHolder>() {

    inner class BarangViewHolder(private val binding: ItemBarangBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(barang: BarangEntity) {
            binding.tvNamaBarang.text = barang.namaBarang
            binding.tvKategori.text = barang.kategori
            binding.tvStok.text = barang.stok.toString()

            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            binding.tvTanggalExpired.text = dateFormat.format(Date(barang.tanggalExpired))

            // Logika pewarnaan berdasarkan tanggal expired
            val today = System.currentTimeMillis()
            val diff = barang.tanggalExpired - today
            val daysDiff = TimeUnit.MILLISECONDS.toDays(diff)

            if (daysDiff < 0) {
                // Sudah expired -> Merah
                binding.cardViewItem.setCardBackgroundColor(Color.parseColor("#FFCDD2")) // Red 100
                binding.tvStatus.text = "Status: SUDAH EXPIRED"
                binding.tvStatus.setTextColor(Color.RED)
            } else if (daysDiff <= 7) {
                // Hampir expired (<= 7 hari) -> Kuning
                binding.cardViewItem.setCardBackgroundColor(Color.parseColor("#FFF9C4")) // Yellow 100
                binding.tvStatus.text = "Status: HAMPIR EXPIRED ($daysDiff hari lagi)"
                binding.tvStatus.setTextColor(Color.parseColor("#F57F17"))
            } else {
                // Masih aman -> Hijau
                binding.cardViewItem.setCardBackgroundColor(Color.parseColor("#C8E6C9")) // Green 100
                binding.tvStatus.text = "Status: AMAN"
                binding.tvStatus.setTextColor(Color.parseColor("#2E7D32"))
            }

            // Klik item untuk edit
            binding.root.setOnClickListener {
                onItemClick(barang)
            }

            // Long click item untuk hapus
            binding.root.setOnLongClickListener {
                onItemLongClick(barang)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BarangViewHolder {
        val binding = ItemBarangBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BarangViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BarangViewHolder, position: Int) {
        holder.bind(listBarang[position])
    }

    override fun getItemCount(): Int = listBarang.size

    fun updateData(newList: List<BarangEntity>) {
        listBarang = newList
        notifyDataSetChanged()
    }
}
