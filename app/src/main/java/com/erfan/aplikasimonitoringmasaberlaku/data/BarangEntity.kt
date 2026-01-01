package com.erfan.aplikasimonitoringmasaberlaku.data

import com.google.firebase.database.Exclude

// Simple Data Class for Firebase. Room annotations have been removed.
data class BarangEntity(
    @get:Exclude // The Firebase key is the ID, not a field within the object.
    var id: String = "",

    var namaBarang: String = "",
    var kategori: String = "",
    var tanggalExpired: Long = 0,
    var stok: Long = 0
) {
    // Empty constructor is required by Firebase for deserialization.
    constructor() : this("", "", "", 0, 0L)

    /**
     * Helper function to convert this object to a Map for Firebase.
     * The ID is excluded because it's used as the key.
     */
    @Exclude
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "namaBarang" to namaBarang,
            "kategori" to kategori,
            "tanggalExpired" to tanggalExpired,
            "stok" to stok
        )
    }
}
