package com.example.fitness.screens

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.widget.EditText
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.fitness.data.AppDatabase
import com.example.fitness.data.Client
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientScreen(db: AppDatabase, onClientClick: (Client) -> Unit = {}) {
    val clients = remember { mutableStateListOf<Client>() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        clients.clear()
        clients.addAll(withContext(Dispatchers.IO) { db.dao().getAllClients() })
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Клиенты") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                showClientDialog(context, db, null) { newClient ->
                    clients.add(newClient)
                }
            }) {
                Text("+")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            items(clients) { client ->
                var expanded by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClientClick(client) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = client.fullName,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = {
                        if (client.phone.isNotBlank()) {
                            val intent = Intent(Intent.ACTION_DIAL)
                            intent.data = Uri.parse("tel:${client.phone}")
                            context.startActivity(intent)
                        } else {
                            AlertDialog.Builder(context)
                                .setTitle("Не указан телефон")
                                .setPositiveButton("Ок") { _, _ -> {}}
                                .show()
                        }
                    }) {
                        Icon(Icons.Default.Call, contentDescription = "Позвонить")
                    }

                    Box {
                        IconButton(onClick = { expanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Меню")
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Редактировать") },
                                onClick = {
                                    expanded = false
                                    showClientDialog(context, db, client) { updatedClient ->
                                        val index = clients.indexOfFirst { it.id == updatedClient.id }
                                        if (index != -1) clients[index] = updatedClient
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить") },
                                onClick = {
                                    expanded = false
                                    AlertDialog.Builder(context)
                                        .setTitle("Удаление клиента")
                                        .setMessage("Вы действительно хотите удалить данного клиента?")
                                        .setPositiveButton("Да") { _, _ ->
                                            CoroutineScope(Dispatchers.IO).launch {
                                                db.dao().deleteClient(client)
                                                withContext(Dispatchers.Main) {
                                                    clients.remove(client)
                                                }
                                            }
                                        }
                                        .setNegativeButton("Нет", null)
                                        .show()
                                }
                            )
                        }
                    }
                }

                Divider(color = Color.Gray, thickness = 0.5.dp)
            }
        }
    }
}

fun showClientDialog(
    context: android.content.Context,
    db: AppDatabase,
    clientToEdit: Client?,
    onSaved: (Client) -> Unit
) {
    val isEdit = clientToEdit != null
    val dialog = AlertDialog.Builder(context)
    dialog.setTitle(if (isEdit) "Редактирование клиента" else "Новый клиент")

    val surnameInput = EditText(context).apply { hint = "Фамилия"; setText(clientToEdit?.surname ?: "") }
    val nameInput = EditText(context).apply { hint = "Имя"; setText(clientToEdit?.name ?: "") }
    val patronymicInput = EditText(context).apply { hint = "Отчество"; setText(clientToEdit?.patronymic ?: "") }
    val phoneInput = EditText(context).apply { hint = "Телефон"; setText(clientToEdit?.phone ?: "") }

    val layout = android.widget.LinearLayout(context).apply {
        orientation = android.widget.LinearLayout.VERTICAL
        setPadding(50, 20, 50, 20)
        addView(surnameInput)
        addView(nameInput)
        addView(patronymicInput)
        addView(phoneInput)
    }

    dialog.setView(layout)

    dialog.setPositiveButton("Сохранить") { _, _ ->
        val newClient = Client(
            id = clientToEdit?.id ?: 0,
            surname = surnameInput.text.toString(),
            name = nameInput.text.toString(),
            patronymic = patronymicInput.text.toString(),
            phone = phoneInput.text.toString()
        )
        CoroutineScope(Dispatchers.IO).launch {
            if (isEdit) db.dao().updateClient(newClient)
            else db.dao().insertClient(newClient)
            withContext(Dispatchers.Main) {
                onSaved(newClient)
            }
        }
    }

    dialog.setNegativeButton("Отмена", null)
    dialog.show()
}
