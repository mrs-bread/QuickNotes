package com.example.quicknotes.forAPI

import android.content.Context
import com.example.quicknotes.AppDatabase
import com.example.quicknotes.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncManager(private val context: Context) {

    private val api = SyncClient.instance

    suspend fun pushNotes(): SyncResult = withContext(Dispatchers.IO){
        try {

            val db= AppDatabase.getDatabase(context)
            val localNotes = db.noteDao().getAllNotesSync()

            if(localNotes.isEmpty()){
                return@withContext SyncResult.Success("Нет заметок для отправки")
            }

            val syncNotes = localNotes.map { note ->
                SyncNote(
                    id=note.id,
                    title = note.title,
                    content = note.content
                )
            }

            val request = SyncRequest(syncNotes)
            val response = api.syncNotes(request)

            if(response.success){
                SyncResult.Success("Отправлено ${syncNotes.size} заметок")
            } else{
                SyncResult.Error("Ошибка сервера")
            }
        } catch (e: Exception){
            SyncResult.Error("Ошибка ${e.message}")
        }
    }

    suspend fun pullAndReplaceNotes(): SyncResult = withContext(Dispatchers.IO){
        try {

            val response = api.getNotes()

            if (response.success){
                val db = AppDatabase.getDatabase(context)

                db.noteDao().deleteAllNotes()

                response.data.forEach { syncNote ->
                    val note = Note(
                        id=0,
                        title= syncNote.title,
                        content = syncNote.content,
                        createdAt = System.currentTimeMillis()
                    )
                    db.noteDao().insert(note)
                }

                SyncResult.Success("Получено ${response.count} заметок")
            } else{
                SyncResult.Error("Ошибка сервера")
            }
        } catch (e: Exception){
            SyncResult.Error("Ошибка ${e.message}")
        }
    }
}

sealed class SyncResult{
    data class Success(val message: String) : SyncResult()
    data class Error(val message: String) : SyncResult()
}