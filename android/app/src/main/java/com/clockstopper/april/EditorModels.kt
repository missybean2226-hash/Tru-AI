package com.clockstopper.april

data class RunRequest(val projectId: String, val fileId: String, val language: String)
data class CloudRun(val id: String, val status: String, val output: String, val error: String?)
