package com.krutledge.isitai.data.model

import kotlinx.serialization.Serializable

@Serializable
data class PackMetadata(
    val id: String,
    val name: String,
    val description: String,
    val itemCount: Int,
    val sizeMb: Double = 0.0,
    val thumbnailUrl: String = ""
)
