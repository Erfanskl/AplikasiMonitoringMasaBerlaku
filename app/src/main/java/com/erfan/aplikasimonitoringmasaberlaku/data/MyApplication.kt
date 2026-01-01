package com.erfan.aplikasimonitoringmasaberlaku.data

import android.app.Application
import com.google.firebase.database.FirebaseDatabase

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Mengaktifkan disk persistence untuk Firebase agar bisa bekerja offline
        FirebaseDatabase.getInstance().setPersistenceEnabled(true)
    }
}
