package org.strawberryfoundations.reply.room.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.room.ReplyRepository
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.sync.AutoSyncManager
import java.util.concurrent.ConcurrentHashMap

class WorkoutSessionViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = ReplyRepository.getInstance(appContext)

    private val sessionByIdCache = ConcurrentHashMap<Long, StateFlow<WorkoutSession?>>()
    private val sessionsByExerciseCache = ConcurrentHashMap<Long, StateFlow<List<WorkoutSession>>>()
    private val sessionsByStatusCache = ConcurrentHashMap<SessionStatus, StateFlow<List<WorkoutSession>>>()

    val allSessions: StateFlow<List<WorkoutSession>> = repository.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<WorkoutSession?> = repository.observeActiveSession()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getSessionById(sessionId: Long): StateFlow<WorkoutSession?> =
        sessionByIdCache.getOrPut(sessionId) {
            repository.observeSessionById(sessionId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun getSessionsByExercise(exerciseId: Long): StateFlow<List<WorkoutSession>> =
        sessionsByExerciseCache.getOrPut(exerciseId) {
            repository.observeSessionsByExercise(exerciseId)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun getSessionsByStatus(status: SessionStatus): StateFlow<List<WorkoutSession>> =
        sessionsByStatusCache.getOrPut(status) {
            repository.observeSessionsByStatus(status)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    suspend fun getSessionByIdOnce(sessionId: Long): WorkoutSession? =
        repository.getSessionByIdOnce(sessionId)

    suspend fun getActiveSessionOnce(): WorkoutSession? =
        repository.getActiveSessionOnce()

    suspend fun getAllIncludingDeletedOnce(): List<WorkoutSession> =
        repository.getAllSessionsIncludingDeletedOnce()

    suspend fun getExerciseForSession(sessionId: Long) =
        repository.getExerciseForSession(sessionId)

    suspend fun countActiveSessions(): Int = repository.countActiveSessions()

    fun insert(session: WorkoutSession, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.insertSession(session)
            onComplete(id)
        }
    }

    fun update(session: WorkoutSession) {
        viewModelScope.launch {
            repository.updateSession(session)
            if (session.status == SessionStatus.COMPLETED || session.status == SessionStatus.CANCELLED) {
                AutoSyncManager.scheduleSync(appContext)
            }
        }
    }

    fun delete(session: WorkoutSession) {
        viewModelScope.launch {
            repository.softDeleteSession(session.id)
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun deleteCompletedSessions() {
        viewModelScope.launch {
            repository.deleteCompletedSessions()
            AutoSyncManager.scheduleSync(appContext)
        }
    }

    fun cancelAllActiveSessions() {
        viewModelScope.launch {
            repository.cancelAllActiveSessions()
            AutoSyncManager.scheduleSync(appContext)
        }
    }
}
