package com.pdfvoicereader.app.timer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

object SleepTimer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val mutableEndsAt = MutableStateFlow<Long?>(null)
    private var job: Job? = null
    val endsAt: StateFlow<Long?> = mutableEndsAt

    fun start(minutes: Int, onExpire: () -> Unit) {
        cancel()
        val end = System.currentTimeMillis() + minutes * 60000L
        mutableEndsAt.value = end
        job = scope.launch {
            while (System.currentTimeMillis() < end) {
                delay(1000)
            }
            mutableEndsAt.value = null
            onExpire()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        mutableEndsAt.value = null
    }
}
