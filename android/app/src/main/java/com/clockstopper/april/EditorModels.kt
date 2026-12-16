package com.clockstopper.april

data class CloudRun(
    val id: String,
    val status: String,
    val output: String,
    val error: String?,
    val exitCode: Int?
)
