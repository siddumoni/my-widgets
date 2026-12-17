package com.aura.widgets.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.aura.widgets.AuraApp

@Composable
inline fun <reified T : ViewModel> auraViewModel(
    key: String? = null,
    crossinline make: (AuraApp, SavedStateHandle) -> T,
): T = viewModel(
    key = key,
    factory = viewModelFactory {
        initializer { make(this[APPLICATION_KEY] as AuraApp, createSavedStateHandle()) }
    },
)
