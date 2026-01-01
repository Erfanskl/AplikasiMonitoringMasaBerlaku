package com.erfan.aplikasimonitoringmasaberlaku

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.erfan.aplikasimonitoringmasaberlaku.data.BarangEntity
import com.erfan.aplikasimonitoringmasaberlaku.databinding.ActivityTambahBarangBinding
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class TambahBarangActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTambahBarangBinding
    private lateinit var database: DatabaseReference
    private var selectedDateTimestamp: Long = 0
    private var isEditMode = false
    private var barangId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTambahBarangBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance().getReference("barang")

        // Check if it's edit mode or add new more safely
        barangId = intent.getStringExtra("id")
        if (barangId != null) {
            isEditMode = true
            binding.etNamaBarang.setText(intent.getStringExtra("nama"))
            binding.etKategori.setText(intent.getStringExtra("kategori"))
            // Use getLongExtra and convert to String for the EditText
            binding.etStok.setText(intent.getLongExtra("stok", 0L).toString())
            selectedDateTimestamp = intent.getLongExtra("expired", 0)

            updateDateLabel()
            binding.btnSimpan.text = "Update Data"
            binding.btnHapus.visibility = View.VISIBLE
        } else {
            isEditMode = false
            binding.btnHapus.visibility = View.GONE
        }

        binding.btnPickDate.setOnClickListener {
            showDatePicker()
        }

        binding.btnSimpan.setOnClickListener {
            simpanData()
        }

        binding.btnHapus.setOnClickListener {
            showDeleteConfirmation()
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        if (selectedDateTimestamp != 0L) {
            calendar.timeInMillis = selectedDateTimestamp
        }

        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val newCalendar = Calendar.getInstance()
                newCalendar.set(year, month, dayOfMonth)
                selectedDateTimestamp = newCalendar.timeInMillis
                updateDateLabel()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    private fun updateDateLabel() {
        if (selectedDateTimestamp != 0L) {
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            binding.tvSelectedDate.text = dateFormat.format(Date(selectedDateTimestamp))
        }
    }

    private fun simpanData() {
        val nama = binding.etNamaBarang.text.toString().trim()
        val kategori = binding.etKategori.text.toString().trim()
        val stokStr = binding.etStok.text.toString().trim()

        // Input Validation
        if (nama.isEmpty() || kategori.isEmpty() || stokStr.isEmpty()) {
            Toast.makeText(this, "Semua field harus diisi!", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedDateTimestamp == 0L) {
            Toast.makeText(this, "Pilih tanggal kadaluarsa!", Toast.LENGTH_SHORT).show()
            return
        }

        val stok = try {
            // Parse to Long
            stokStr.toLong()
        } catch (e: NumberFormatException) {
            Toast.makeText(this, "Stok harus berupa angka!", Toast.LENGTH_SHORT).show()
            return
        }

        val barang = BarangEntity(
            id = if (isEditMode) barangId!! else "", // This is now safe
            namaBarang = nama,
            kategori = kategori,
            tanggalExpired = selectedDateTimestamp,
            stok = stok // Now a Long
        )

        if (isEditMode) {
            updateFirebase(barang)
        } else {
            saveToFirebase(barang)
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Hapus Barang")
            .setMessage("Apakah Anda yakin ingin menghapus barang ini?")
            .setPositiveButton("Hapus") { _, _ ->
                barangId?.let { deleteFromFirebase(it) }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
    
    // Function to save to Firebase
    private fun saveToFirebase(barang: BarangEntity) {
        val key = database.push().key
        if (key == null) {
            Toast.makeText(this, "Gagal membuat ID unik.", Toast.LENGTH_SHORT).show()
            return
        }
        barang.id = key
        database.child(key).setValue(barang.toMap())
            .addOnSuccessListener {
                Toast.makeText(this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal menyimpan data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // Function to update to Firebase
    private fun updateFirebase(barang: BarangEntity) {
        database.child(barang.id).setValue(barang.toMap())
            .addOnSuccessListener {
                Toast.makeText(this, "Data berhasil diupdate", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal mengupdate data: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // Function to delete from Firebase
    private fun deleteFromFirebase(id: String) {
        database.child(id).removeValue()
            .addOnSuccessListener {
                Toast.makeText(this, "Barang berhasil dihapus", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal menghapus barang: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
