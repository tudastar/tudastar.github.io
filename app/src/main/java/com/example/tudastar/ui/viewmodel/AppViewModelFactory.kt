package com.example.tudastar.ui.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tudastar.AppContainer
import com.example.tudastar.TudastarApplication

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as TudastarApplication).container

/** A ViewModel-ek gyára: az AppContainer függőségeit adja át. */
val AppViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val c = container()
        ExamViewModel(c.repository, c.learningRewards, createSavedStateHandle())
    }
    initializer {
        val c = container()
        ExploreViewModel(c.repository, c.companionManager, c.parentSettings, createSavedStateHandle())
    }
}
