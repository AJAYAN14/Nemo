package com.jian.nemo.core.common.util

class NemoLogger(private val tag: String) {
    fun info(message: String) {
        println("[$tag][INFO] $message")
    }

    fun warn(message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            println("[$tag][WARN] $message: ${throwable.message}")
        } else {
            println("[$tag][WARN] $message")
        }
    }
}
