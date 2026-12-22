package com.github.damontecres.wholphin.ui.launcher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.launcher.InstalledApp
import com.github.damontecres.wholphin.launcher.InstalledAppsRepository
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.nav.Destination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class AppListFilter {
    TV_ONLY,
    ALL,
}

@HiltViewModel
class AppsViewModel
    @Inject
    constructor(
        private val repository: InstalledAppsRepository,
        val navigationManager: NavigationManager,
    ) : ViewModel() {
        val allApps: StateFlow<List<InstalledApp>> = repository.installedApps
        val pinnedApps: StateFlow<List<InstalledApp>> = repository.pinnedApps
        val hiddenPackages: StateFlow<Set<String>> = repository.hiddenPackages

        val pinnedPackageSet: StateFlow<Set<String>> =
            pinnedApps
                .map { list -> list.map { it.packageName }.toSet() }
                .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

        private val _filter = MutableStateFlow(AppListFilter.TV_ONLY)
        val filter: StateFlow<AppListFilter> = _filter.asStateFlow()

        private val _showHidden = MutableStateFlow(false)
        val showHidden: StateFlow<Boolean> = _showHidden.asStateFlow()

        fun setFilter(filter: AppListFilter) {
            _filter.value = filter
        }

        fun toggleShowHidden() {
            _showHidden.value = !_showHidden.value
        }

        fun refresh() {
            repository.refresh()
        }

        fun launchApp(app: InstalledApp) {
            repository.launchApp(app)
        }

        fun togglePin(packageName: String) {
            repository.togglePin(packageName)
        }

        fun movePinLeft(packageName: String) {
            repository.movePin(packageName, -1)
        }

        fun movePinRight(packageName: String) {
            repository.movePin(packageName, 1)
        }

        fun toggleHidden(packageName: String) {
            repository.toggleHidden(packageName)
        }

        fun openAllApps() {
            navigationManager.navigateToFromDrawer(Destination.Apps)
        }
    }
