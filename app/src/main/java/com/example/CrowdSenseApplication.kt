package com.example

import android.app.Application
import com.example.data.SignalDatabase
import com.example.data.SignalRepository

class CrowdSenseApplication : Application() {
    val database by lazy { SignalDatabase.getDatabase(this) }
    val repository by lazy { SignalRepository(database.signalDao()) }
}
