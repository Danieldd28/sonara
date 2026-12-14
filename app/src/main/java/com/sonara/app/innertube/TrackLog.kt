package com.sonara.app.innertube

import android.util.Log
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

object TrackLog {
    fun d(tag: String, message: String, about: String? = null) {
        Log.d(tag, message)
    }

    fun i(tag: String, message: String, about: String? = null) {
        Log.i(tag, message)
    }

    fun w(tag: String, message: String, about: String? = null) {
        Log.w(tag, message)
    }

    fun w(tag: String, message: String, error: Throwable, about: String? = null) {
        Log.w(tag, message, error)
    }

    fun e(tag: String, message: String, about: String? = null) {
        Log.e(tag, message)
    }

    fun e(tag: String, message: String, error: Throwable, about: String? = null) {
        Log.e(tag, message, error)
    }

    fun about(id: String?): CoroutineContext = EmptyCoroutineContext
}
