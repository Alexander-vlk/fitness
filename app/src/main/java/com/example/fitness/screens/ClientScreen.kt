package com.example.fitness.screens

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.widget.EditText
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientScreen(
    db: AppDatabase,
    onNavigateToMembership: (Client) -> Unit  // Изменено с onClientClick на onNavigateToMembership
) {
    val clients = remember { mutableStateListOf<Client>() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        clients.clear()
        clients.addAll(withContext(Dispatchers.IO) { db.dao().getAllClients() })
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Список клиентов") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                showClientDialog(context, db, null, lifecycleOwner) { newClient ->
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

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable {
                            onNavigateToMembership(client)  // Навигация на MembershipScreen
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = client.fullName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (client.phone.isNotBlank()) {
                                Text(
                                    text = client.phone,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (client.phone.isNotBlank()) {
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:${client.phone}")
                                    }
                                    context.startActivity(intent)
                                } else {
                                    AlertDialog.Builder(context)
                                        .setTitle("Не указан телефон")
                                        .setMessage("У этого клиента не указан номер телефона")
                                        .setPositiveButton("Ок") { _, _ -> }
                                        .show()
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Call,
                                contentDescription = "Позвонить",
                                tint = MaterialTheme.colorScheme.primary
                            )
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
                                        showClientDialog(context, db, client, lifecycleOwner) { updatedClient ->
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
                                            .setMessage("Вы действительно хотите удалить клиента ${client.fullName}?")
                                            .setPositiveButton("Да") { _, _ ->
                                                lifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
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
                }
            }
        }
    }
}

fun showClientDialog(
    context: android.content.Context,
    db: AppDatabase,
    clientToEdit: Client?,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onSaved: (Client) -> Unit
) {
    val isEdit = clientToEdit != null
    val dialog = AlertDialog.Builder(context)
    dialog.setTitle(if (isEdit) "Редактирование клиента" else "Новый клиент")

    val surnameInput = EditText(context).apply {
        hint = "Фамилия"
        setText(clientToEdit?.surname ?: "")
    }
    val nameInput = EditText(context).apply {
        hint = "Имя"
        setText(clientToEdit?.name ?: "")
    }
    val patronymicInput = EditText(context).apply {
        hint = "Отчество"
        setText(clientToEdit?.patronymic ?: "")
    }
    val phoneInput = EditText(context).apply {
        hint = "Телефон"
        setText(clientToEdit?.phone ?: "")
    }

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

        lifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            if (isEdit) {
                db.dao().updateClient(newClient)
            } else {
                db.dao().insertClient(newClient)
            }
            withContext(Dispatchers.Main) {
                onSaved(newClient)
            }
        }
    }

    dialog.setNegativeButton("Отмена", null)
    dialog.show()
}