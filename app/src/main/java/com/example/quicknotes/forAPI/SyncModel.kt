package com.example.quicknotes.forAPI

data class SyncNote(
    val id: Long,
    val title: String,
    val content: String
)

data class GetNotesResponse(
    val success: Boolean,
    val data: List<SyncNote>,
    val count: Int
)

data class SyncResponse(
    val success: Boolean,
    val message: String,
    val data: List<SyncNote>?=null
)

data class SyncRequest(
    val notes: List<SyncNote>
)