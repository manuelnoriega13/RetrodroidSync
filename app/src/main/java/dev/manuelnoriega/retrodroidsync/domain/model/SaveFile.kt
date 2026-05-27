package dev.manuelnoriega.retrodroidsync.domain.model

data class SaveFile(
    val name: String,
    val size: Long,
    val lastModified: Long,
    val mimeType: String
)
