package org.strawberryfoundations.reply.room.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.sync.AutoSyncManager
import java.util.concurrent.ConcurrentHashMap

class WorkoutSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(application).workoutSessionDao()

    private val sessionByIdCache = ConcurrentHashMap<Long, StateFlow<WorkoutSession?>>()
    private val sessionsByExerciseCache = ConcurrentHashMap<Long, StateFlow<List<WorkoutSession>>>()
    private val sessionsByStatusCache = ConcurrentHashMap<SessionStatus, StateFlow<List<WorkoutSession>>>()

    val allSessions: StateFlow<List<WorkoutSession>> = dao.getAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<WorkoutSession?> = dao.getActiveSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getSessionById(sessionId: Long): StateFlow<WorkoutSession?> =
        sessionByIdCache.getOrPut(sessionId) {
            dao.getSessionById(sessionId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun getSessionsByExercise(exerciseId: Long): StateFlow<List<WorkoutSession>> =
        sessionsByExerciseCache.getOrPut(exerciseId) {
            dao.getSessionsByExercise(exerciseId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun getSessionsByStatus(status: SessionStatus): StateFlow<List<WorkoutSession>> =
        sessionsByStatusCache.getOrPut(status) {
            dao.getSessionsByStatus(status)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    suspend fun getSessionByIdOnce(sessionId: Long): WorkoutSession? =
        dao.getSessionByIdOnce(sessionId)

    suspend fun getActiveSessionOnce(): WorkoutSession? =
        dao.getActiveSessionOnce()

    suspend fun getAllIncludingDeletedOnce(): List<WorkoutSession> =
        dao.getAllIncludingDeletedOnce()

    suspend fun getExerciseForSession(sessionId: Long) = dao.getExerciseById(sessionId)

    suspend fun countActiveSessions(): Int = dao.countActiveSessions()

    fun insert(session: WorkoutSession, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = dao.insert(session)
            onComplete(id)
        }
    }

    fun update(session: WorkoutSession) {
        viewModelScope.launch {
            dao.update(session)
            if (session.status == SessionStatus.COMPLETED || session.status == SessionStatus.CANCELLED) {
                AutoSyncManager.scheduleSync(appContext)
            }
        }
    }

    fun delete(session: WorkoutSession) {
        viewModelScope.launch {
            dao.softDelete(session.id)
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun deleteCompletedSessions() {
        viewModelScope.launch {
            dao.deleteCompletedSessions()
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun cancelAllActiveSessions() {
        viewModelScope.launch {
            dao.cancelAllActiveSessions()
            AutoSyncManager.scheduleSync(appContext)
        }
    }
}
