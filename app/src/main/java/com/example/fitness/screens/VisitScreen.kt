package com.example.fitness.screens

import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.fitness.data.AppDatabase
import com.example.fitness.data.Membership
import com.example.fitness.data.Visit
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitScreen(
    db: AppDatabase,
    membership: Membership,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val visits = remember { mutableStateListOf<Visit>() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(membership.id) {
        visits.clear()
        visits.addAll(db.dao().getVisitsByMembershipId(membership.id))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Посещения - ${membership.name}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                showVisitDialog(
                    context = context,
                    db = db,
                    visitToEdit = null,
                    membershipId = membership.id,
                    onSaved = { newVisit ->
                        visits.add(0, newVisit) // Добавляем в начало списка
                    },
                    lifecycleOwner = lifecycleOwner
                )
            }) {
                Icon(Icons.Default.Add, contentDescription = "Добавить посещение")
            }
        }
    ) { padding ->
        if (visits.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Нет посещений",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(visits) { visit ->
                    var expanded by remember { mutableStateOf(false) }
                    val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                    val date = Date(visit.date)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dateFormat.format(date),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Посещение #${visit.id}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                        text = { Text("Редактировать дату") },
                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                        onClick = {
                                            expanded = false
                                            showVisitDialog(
                                                context = context,
                                                db = db,
                                                visitToEdit = visit,
                                                membershipId = membership.id,
                                                onSaved = { updated ->
                                                    val index = visits.indexOfFirst { it.id == updated.id }
                                                    if (index != -1) visits[index] = updated
                                                },
                                                lifecycleOwner = lifecycleOwner
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Удалить") },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                        onClick = {
                                            expanded = false
                                            showVisitConfirmDialog(  // Изменено здесь
                                                context,
                                                "Удаление посещения",
                                                "Вы действительно хотите удалить это посещение?"
                                            ) {
                                                lifecycleOwner.lifecycleScope.launch {
                                                    db.dao().deleteVisit(visit)
                                                    visits.remove(visit)
                                                }
                                            }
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
}

fun showVisitDialog(
    context: Context,
    db: AppDatabase,
    visitToEdit: Visit?,
    membershipId: Int,
    onSaved: (Visit) -> Unit,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner
) {
    val isEdit = visitToEdit != null
    val dialog = AlertDialog.Builder(context)
    dialog.setTitle(if (isEdit) "Редактирование посещения" else "Новое посещение")

    val dateInput = EditText(context).apply {
        hint = "Дата и время (дд.мм.гггг чч:мм)"
        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        setText(visitToEdit?.date?.let { dateFormat.format(Date(it)) } ?: dateFormat.format(Date()))
    }

    val layout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(50, 20, 50, 20)
        addView(dateInput)
    }

    dialog.setView(layout)

    dialog.setPositiveButton("Сохранить") { _, _ ->
        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val date = try {
            dateFormat.parse(dateInput.text.toString())?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }

        val newVisit = Visit(
            id = visitToEdit?.id ?: 0,
            date = date,
            membershipId = membershipId
        )

        lifecycleOwner.lifecycleScope.launch {
            if (isEdit) {
                db.dao().updateVisit(newVisit)
                onSaved(newVisit)
            } else {
                val id = db.dao().insertVisit(newVisit)
                onSaved(newVisit)
            }
        }
    }

    dialog.setNegativeButton("Отмена", null)
    dialog.show()
}

fun showVisitConfirmDialog(context: Context, title: String, message: String, onConfirm: () -> Unit) {
    AlertDialog.Builder(context)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("Да") { _, _ -> onConfirm() }
        .setNegativeButton("Нет", null)
        .show()
}
