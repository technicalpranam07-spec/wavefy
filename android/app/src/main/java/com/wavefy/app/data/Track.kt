package com.wavefy.app.data

data class Track(
    val id: String,
    val source: String,
    val title: String,
    val artist: String,
    val album: String,
    val artwork: String?,
    val durationSec: Int,
    val isPreview: Boolean,
    val streamUrl: String
)
