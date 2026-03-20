package com.example.quicknotes

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.quicknotes.databinding.ActivityMainBinding
import com.example.quicknotes.forAPI.SyncManager
import com.example.quicknotes.forAPI.SyncResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var adapter: NoteAdapter

    private lateinit var syncManager: SyncManager
    private val mainScope = CoroutineScope(Dispatchers.Main+ Job())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        noteViewModel = ViewModelProvider(this).get(NoteViewModel::class.java)

        syncManager = SyncManager(this)

        // RecyclerView
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = NoteAdapter(emptyList(),
            onItemClick = { note ->
                showEditDialog(note)
            },
            onItemLongClick = { note ->
                showDeleteDialog(note)
            }
        )
        binding.recyclerView.adapter = adapter

        // Наблюдение за изменениями
        noteViewModel.allNotes.observe(this) { notes ->
            adapter = NoteAdapter(notes,
                onItemClick = { note ->
                    showEditDialog(note)
                },
                onItemLongClick = { note ->
                    showDeleteDialog(note)
                }
            )
            binding.recyclerView.adapter = adapter
        }

        // Обработка добавления
        binding.btnAdd.setOnClickListener {
            val title = binding.editTextTitle.text.toString().trim()
            val content = binding.editTextContent.text.toString().trim()

            if (title.isNotEmpty() && content.isNotEmpty()) {
                val note = Note(title = title, content = content)
                noteViewModel.insert(note)

                binding.editTextTitle.text.clear()
                binding.editTextContent.text.clear()

                Toast.makeText(this, "Заметка добавлена", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnPush.setOnClickListener {
            mainScope.launch {
                binding.textViewStatus.text="Отправка на сервер..."
                disableButtons(true)

                val result = withContext(Dispatchers.IO){
                    syncManager.pushNotes()
                }

                handleSyncResult(result)
                disableButtons(false)
            }
        }

        binding.btnPull.setOnClickListener {
            mainScope.launch {
                binding.textViewStatus.text="Получение с сервера..."
                disableButtons(true)

                val result = withContext(Dispatchers.IO){
                    syncManager.pullAndReplaceNotes()
                }

                handleSyncResult(result)
                disableButtons(false)
            }
        }
    }

    private fun showEditDialog(note: Note) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Редактировать заметку")

        val inputTitle = android.widget.EditText(this).apply {
            setText(note.title)
        }
        val inputContent = android.widget.EditText(this).apply {
            setText(note.content)
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(50, 20, 50, 10)
            addView(inputTitle)
            addView(inputContent)
        }

        builder.setView(layout)

        builder.setPositiveButton("Сохранить") { _ , which ->
            val updatedNote = note.copy(
                title = inputTitle.text.toString(),
                content = inputContent.text.toString()
            )
            noteViewModel.update(updatedNote)
            Toast.makeText(this, "Заметка обновлена", Toast.LENGTH_SHORT).show()
        }

        builder.setNegativeButton("Отмена", null)
        builder.show()
    }

    private fun showDeleteDialog(note: Note) {
        AlertDialog.Builder(this)
            .setTitle("Удалить заметку")
            .setMessage("Вы уверены, что хотите удалить эту заметку?")
            .setPositiveButton("Удалить") { _ , which ->
                noteViewModel.delete(note)
                Toast.makeText(this, "Заметка удалена", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun disableButtons(disable: Boolean){
        binding.btnPush.isEnabled=!disable
        binding.btnPull.isEnabled=!disable
        binding.btnAdd.isEnabled=!disable
    }

    private fun handleSyncResult(result: SyncResult){
        when(result){
            is SyncResult.Success ->{
                binding.textViewStatus.text=result.message.toString()
                Toast.makeText(this,result.message,Toast.LENGTH_SHORT).show()
            }
            is SyncResult.Error->{
                binding.textViewStatus.text=result.message.toString()
                Toast.makeText(this,result.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

}