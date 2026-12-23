package com.deckwatch.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deckwatch.core.datastore.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The tab chrome's own state: whether the disclaimer still has to be accepted, and whether the officer
 * has dismissed the strip that repeats it.
 *
 * It starts hidden and appears once the stored preference says it should, so a device that has it
 * dismissed never flashes the strip on the way in.
 */
@HiltViewModel
class NotesChromeViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    val footerVisible: StateFlow<Boolean> = preferences.userPreferences
        .map { !it.notesFooterDismissed }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = false,
        )

    /**
     * True only while the §17.6 disclaimer has never been accepted on this phone. Onboarding records
     * the acceptance, so in practice this is false; the tab used to keep its own forgetful flag and
     * asked again every time the app was started.
     */
    val disclaimerPending: StateFlow<Boolean> = preferences.userPreferences
        .map { !it.disclaimerAccepted }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = false,
        )

    fun dismissFooter() {
        viewModelScope.launch { preferences.setNotesFooterDismissed(true) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
