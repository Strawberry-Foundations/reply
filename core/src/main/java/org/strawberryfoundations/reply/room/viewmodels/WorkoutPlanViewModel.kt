package org.strawberryfoundations.reply.room.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.sync.AutoSyncManager

class WorkoutPlanViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(application).workoutPlanDao()

    val plans: StateFlow<List<WorkoutPlan>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun insert(plan: WorkoutPlan) {
        viewModelScope.launch {
            dao.insert(plan.copy(updatedAt = System.currentTimeMillis()))
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun update(plan: WorkoutPlan) {
        viewModelScope.launch {
            dao.update(plan.copy(updatedAt = System.currentTimeMillis()))
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun delete(plan: WorkoutPlan) {
        viewModelScope.launch {
            dao.softDelete(plan.id)
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    suspend fun getAllIncludingDeletedOnce(): List<WorkoutPlan> =
        dao.getAllIncludingDeletedOnce()
}
