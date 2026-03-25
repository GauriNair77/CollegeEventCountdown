package com.example.cef

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CountdownViewModel(application: Application) : AndroidViewModel(application) {
    var uiState = CountdownUiState()
        private set

    init {
        // Keep countdown values fresh without forcing users to interact with the UI.
        viewModelScope.launch {
            while (isActive) {
                uiState = uiState.copy(nowMillis = System.currentTimeMillis())
                delay(1_000)
            }
        }
        syncService()
    }

    fun addEvent(title: String, location: String, startAtMillis: Long, category: String = "Other") {
        val trimmedTitle = title.trim()
        val trimmedLocation = location.trim()
        if (trimmedTitle.isEmpty() || startAtMillis <= System.currentTimeMillis()) return

        val newEvent = CollegeEvent(
            id = System.currentTimeMillis(),
            title = trimmedTitle,
            location = trimmedLocation,
            startAtMillis = startAtMillis,
            category = category
        )
        val updatedEvents = (uiState.events + newEvent).sortedBy { it.startAtMillis }
        uiState = uiState.copy(events = updatedEvents)
        syncService()
    }

    fun removeEvent(eventId: Long) {
        uiState = uiState.copy(events = uiState.events.filterNot { it.id == eventId })
        syncService()
    }

    private fun syncService() {
        val nextEvent = uiState.events.firstOrNull { it.startAtMillis > System.currentTimeMillis() }
        val appContext = getApplication<Application>()

        if (nextEvent == null) {
            EventReminderStore.clear(appContext)
            CountdownForegroundService.stop(appContext)
            return
        }

        EventReminderStore.save(appContext, nextEvent)
        CountdownForegroundService.start(appContext, nextEvent.title, nextEvent.startAtMillis)
    }
}

data class CountdownUiState(
    val events: List<CollegeEvent> = sampleEvents(),
    val nowMillis: Long = System.currentTimeMillis()
)

data class CollegeEvent(
    val id: Long,
    val title: String,
    val location: String,
    val startAtMillis: Long,
    val category: String = "Other"
)

private fun sampleEvents(): List<CollegeEvent> {
    val now = System.currentTimeMillis()
    return listOf(
        CollegeEvent(
            id = 1,
            title = "Coding Marathon",
            location = "Lab Block A",
            startAtMillis = now + 1000L * 60 * 60 * 5,
            category = "Fest"
        ),
        CollegeEvent(
            id = 2,
            title = "Cultural Night",
            location = "Open Air Theater",
            startAtMillis = now + 1000L * 60 * 60 * 26,
            category = "Fest"
        ),
        CollegeEvent(
            id = 3,
            title = "Mid Semester Exam",
            location = "Exam Hall",
            startAtMillis = now + 1000L * 60 * 60 * 72,
            category = "Exam"
        ),
        CollegeEvent(
            id = 4,
            title = "AI/ML Seminar",
            location = "Auditorium",
            startAtMillis = now + 1000L * 60 * 60 * 48,
            category = "Seminar"
        )
    )
}




