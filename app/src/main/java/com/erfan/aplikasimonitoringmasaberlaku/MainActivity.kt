package com.erfan.aplikasimonitoringmasaberlaku

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.erfan.aplikasimonitoringmasaberlaku.adapter.BarangAdapter
import com.erfan.aplikasimonitoringmasaberlaku.data.BarangEntity
import com.erfan.aplikasimonitoringmasaberlaku.databinding.ActivityMainBinding
import com.google.firebase.database.*
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: BarangAdapter
    private val listBarang = ArrayList<BarangEntity>() // This will be the main data source now
    private val filteredList = ArrayList<BarangEntity>()
    private lateinit var database: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().getReference("barang")

        setupRecyclerView()
        setupSearchAndFilter()
        setupFirebaseListener()

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, TambahBarangActivity::class.java))
        }

        binding.btnDeleteAll.setOnClickListener {
            if (listBarang.isNotEmpty()) {
                showDeleteAllDialog()
            } else {
                Toast.makeText(this, "Tidak ada data untuk dihapus", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupRecyclerView() {
        // The adapter now uses the filteredList, which will be updated directly
        adapter = BarangAdapter(filteredList, 
            onItemClick = { barang ->
                val intent = Intent(this, TambahBarangActivity::class.java)
                intent.putExtra("id", barang.id)
                intent.putExtra("nama", barang.namaBarang)
                intent.putExtra("kategori", barang.kategori)
                intent.putExtra("expired", barang.tanggalExpired)
                intent.putExtra("stok", barang.stok)
                startActivity(intent)
            },
            onItemLongClick = { barang ->
                showDeleteDialog(barang)
            }
        )
        binding.rvBarang.layoutManager = LinearLayoutManager(this)
        binding.rvBarang.adapter = adapter
    }

    private fun setupSearchAndFilter() {
        val filterOptions = arrayOf("Semua", "Aman", "Hampir Expired", "Expired")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterOptions)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerFilter.adapter = spinnerAdapter

        binding.spinnerFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilter()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupFirebaseListener() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listBarang.clear()
                for (data in snapshot.children) {
                    try {
                        val barang = data.getValue(BarangEntity::class.java)
                        if (barang != null) {
                            barang.id = data.key ?: ""
                            listBarang.add(barang)
                        }
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Error parsing Firebase data for key: ${data.key}", e)
                    }
                }
                // Data has changed, now update UI
                updateDashboard(listBarang)
                applyFilter()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@MainActivity, "Gagal memuat data dari Firebase.", Toast.LENGTH_SHORT).show()
                Log.e("MainActivity", "Firebase onCancelled", error.toException())
            }
        })
    }

    private fun applyFilter() {
        val query = binding.etSearch.text.toString().trim().lowercase()
        val filterPosition = binding.spinnerFilter.selectedItemPosition
        val today = System.currentTimeMillis()

        filteredList.clear()

        for (item in listBarang) {
            val matchesSearch = item.namaBarang.lowercase().contains(query) || item.kategori.lowercase().contains(query)

            val diff = item.tanggalExpired - today
            val daysDiff = TimeUnit.MILLISECONDS.toDays(diff)
            
            val matchesStatus = when (filterPosition) {
                0 -> true // Semua
                1 -> daysDiff > 7 // Aman
                2 -> daysDiff in 0..7 // Hampir Expired (0-7 hari)
                3 -> daysDiff < 0 // Expired
                else -> true
            }

            if (matchesSearch && matchesStatus) {
                filteredList.add(item)
            }
        }
        // Notify the adapter that the filtered list has changed
        adapter.notifyDataSetChanged()
    }

    private fun updateDashboard(data: List<BarangEntity>) {
        binding.tvTotalBarang.text = data.size.toString()
        val today = System.currentTimeMillis()
        val expiredCount = data.count { (it.tanggalExpired - today) < 0 }
        binding.tvExpiredCount.text = expiredCount.toString()
    }

    private fun showDeleteDialog(barang: BarangEntity) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Barang")
            .setMessage("Apakah Anda yakin ingin menghapus ${barang.namaBarang}?")
            .setPositiveButton("Hapus") { _, _ ->
                deleteFromFirebase(barang)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showDeleteAllDialog() {
        AlertDialog.Builder(this)
            .setTitle("Hapus Semua Data")
            .setMessage("Apakah Anda yakin ingin menghapus SEMUA data barang? Tindakan ini tidak dapat dibatalkan.")
            .setPositiveButton("Hapus Semua") { _, _ ->
                deleteAllFromFirebase()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteFromFirebase(barang: BarangEntity) {
        // Deleting from Firebase will trigger the listener, which will update the UI
        database.child(barang.id).removeValue()
            .addOnSuccessListener {
                Toast.makeText(this@MainActivity, "Barang dihapus", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this@MainActivity, "Gagal menghapus barang", Toast.LENGTH_SHORT).show()
            }
    }

    private fun deleteAllFromFirebase() {
        // Deleting from Firebase will trigger the listener, which will update the UI
        database.removeValue()
            .addOnSuccessListener {
                Toast.makeText(this@MainActivity, "Semua data berhasil dihapus", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this@MainActivity, "Gagal menghapus semua data", Toast.LENGTH_SHORT).show()
            }
    }
}
