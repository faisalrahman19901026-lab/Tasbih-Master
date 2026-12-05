package com.tasbi_master.app.data.local

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/*
 * Coroutine bridges for Google Play Services / Firebase [Task] results.
 *
 * Keeping these small helpers local avoids adding another dependency while
 * still letting callers await success/failure instead of firing a request and
 * reporting "done" before the network call has actually completed.
 */

/** Awaits a Task and returns its result, rethrowing the underlying failure. */
internal suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        val failure = task.exception
        if (task.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            cont.resume(task.result as T)
        } else {
            cont.resumeWithException(
                failure ?: IllegalStateException("Task failed without an exception")
            )
        }
    }
}

/** Awaits a Task that has no useful result (e.g. `Task<Void>`). */
internal suspend fun Task<*>.awaitCompletion() {
    suspendCancellableCoroutine<Unit> { cont ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                cont.resume(Unit)
            } else {
                cont.resumeWithException(
                    task.exception ?: IllegalStateException("Task failed without an exception")
                )
            }
        }
    }
}
