package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.database.DmrDatabase
import com.example.data.repository.LauncherRepository

/**
 * Factory for creating LauncherViewModel with dependencies.
 */
class LauncherViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
            val db = DmrDatabase.getInstance(application)
            val repo = LauncherRepository(application, db.dmrDao())
            @Suppress("UNCHECKED_CAST")
            return LauncherViewModel(application, repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
