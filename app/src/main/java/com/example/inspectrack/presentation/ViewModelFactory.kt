package com.example.inspectrack.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.inspectrack.di.AppContainer

class ViewModelFactory<T : ViewModel>(
    private val container: AppContainer,
    private val creator: (AppContainer) -> T
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
        return creator(container) as VM
    }
}
