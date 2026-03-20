package com.example.quicknotes.forAPI

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface SyncApi {
    @GET("/notes")
    suspend fun getNotes(): GetNotesResponse

    @POST("/sync")
    suspend fun syncNotes(@Body request: SyncRequest): SyncResponse
}