package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.IronLogDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.WorkoutRepository
import com.example.ui.IronLogApp
import com.example.ui.viewmodel.IronLogViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = IronLogDatabase.getInstance(applicationContext)
        val repository = WorkoutRepository(database.workoutDao())
        val preferences = UserPreferencesRepository(applicationContext)

        setContent {
            val viewModel: IronLogViewModel = viewModel(
                factory = IronLogViewModel.Factory(
                    repository = repository,
                    preferences = preferences
                )
            )
            IronLogApp(viewModel = viewModel)
        }
    }
}
