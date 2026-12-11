package org.strawberryfoundations.reply.room.viewmodels

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.core.util.contrastColor
import org.strawberryfoundations.reply.core.util.darkenColor
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.sync.AutoSyncManager


data class ExerciseUi(
    val exercise: Exercise,
    val buttonColor: Color,
    val fgColor: Color,
    val secondaryBgColor: Color,
    val secondaryTextColor: Color,
)


class ExerciseViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(application).trainingDao()

    val trainings: StateFlow<List<Exercise>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedTrainings: StateFlow<List<Exercise>> = dao.getAllArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI model with precomputed colors to avoid repeated color conversions in Compose
    val trainingsUi: StateFlow<List<ExerciseUi>> = dao.getAll()
        .map { list ->
            list.map { e ->
                val button = hexToColor(e.color)
                val fg = contrastColor(button)
                val secBg = darkenColor(button)
                val secText = contrastColor(secBg)
                ExerciseUi(
                    exercise = e,
                    buttonColor = button,
                    fgColor = fg,
                    secondaryBgColor = secBg,
                    secondaryTextColor = secText
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun insert(training: Exercise) {
        viewModelScope.launch {
            dao.insert(training.copy(updatedAt = System.currentTimeMillis()))
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun update(training: Exercise) {
        viewModelScope.launch {
            dao.update(training.copy(updatedAt = System.currentTimeMillis()))
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun delete(training: Exercise) {
        viewModelScope.launch {
            dao.softDelete(training.id)
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun setArchived(id: Long, archived: Boolean) {
        viewModelScope.launch {
            dao.setArchived(id, archived)
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    suspend fun getAllIncludingArchivedOnce(): List<Exercise> =
        dao.getAllIncludingArchivedOnce()

    suspend fun getAllIncludingDeletedOnce(): List<Exercise> =
        dao.getAllIncludingDeletedOnce()
}
