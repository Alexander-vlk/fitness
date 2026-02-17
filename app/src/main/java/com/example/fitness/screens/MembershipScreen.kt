package com.example.fitness.screens

import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.fitness.data.AppDatabase
import com.example.fitness.data.Client
import com.example.fitness.data.Membership
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembershipScreen(
    db: AppDatabase,
    client: Client,
    onNavigateToVisits: (Membership) -> Unit,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val memberships = remember { mutableStateListOf<Membership>() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        memberships.clear()
        memberships.addAll(db.dao().getMembershipsByClientId(client.id))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Абонементы") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                showMembershipDialog(
                    context = context,
                    db = db,
                    membershipToEdit = null,
                    clientId = client.id,
                    onSaved = { newMembership ->
                        memberships.add(newMembership)
                    },
                    lifecycleOwner = lifecycleOwner
                )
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
            items(memberships) { membership ->
                var expanded by remember { mutableStateOf(false) }
                val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable {
                            onNavigateToVisits(membership)
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = membership.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "С: ${dateFormat.format(Date(membership.dateStart))} До: ${dateFormat.format(Date(membership.dateEnd))}",
                                style = MaterialTheme.typography.bodyMedium,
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
                                    text = { Text("Редактировать") },
                                    onClick = {
                                        expanded = false
                                        showMembershipDialog(
                                            context = context,
                                            db = db,
                                            membershipToEdit = membership,
                                            clientId = client.id,
                                            onSaved = { updated ->
                                                val index = memberships.indexOfFirst { it.id == updated.id }
                                                if (index != -1) memberships[index] = updated
                                            },
                                            lifecycleOwner = lifecycleOwner
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Удалить") },
                                    onClick = {
                                        expanded = false
                                        showConfirmDialog(
                                            context,
                                            "Удаление абонемента",
                                            "Вы действительно хотите удалить данный абонемент?"
                                        ) {
                                            lifecycleOwner.lifecycleScope.launch {
                                                db.dao().deleteMembership(membership)
                                                memberships.remove(membership)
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

fun showMembershipDialog(
    context: Context,
    db: AppDatabase,
    membershipToEdit: Membership?,
    clientId: Int,
    onSaved: (Membership) -> Unit,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner
) {
    val isEdit = membershipToEdit != null
    val dialog = AlertDialog.Builder(context)
    dialog.setTitle(if (isEdit) "Редактирование абонемента" else "Новый абонемент")

    val nameInput = EditText(context).apply {
        hint = "Название"
        setText(membershipToEdit?.name ?: "")
    }
    val dateStartInput = EditText(context).apply {
        hint = "Дата начала (дд.мм.гггг)"
        setText(membershipToEdit?.dateStart?.let {
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(it))
        } ?: "")
    }
    val dateEndInput = EditText(context).apply {
        hint = "Дата окончания (дд.мм.гггг)"
        setText(membershipToEdit?.dateEnd?.let {
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(it))
        } ?: "")
    }

    val layout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(50, 20, 50, 20)
        addView(nameInput)
        addView(dateStartInput)
        addView(dateEndInput)
    }

    dialog.setView(layout)

    dialog.setPositiveButton("Сохранить") { _, _ ->
        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val start = try {
            dateFormat.parse(dateStartInput.text.toString())?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
        val end = try {
            dateFormat.parse(dateEndInput.text.toString())?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }

        val newMembership = Membership(
            id = membershipToEdit?.id ?: 0,
            name = nameInput.text.toString(),
            dateStart = start,
            dateEnd = end,
            clientId = clientId
        )

        lifecycleOwner.lifecycleScope.launch {
            if (isEdit) {
                db.dao().updateMembership(newMembership)
            } else {
                onSaved(newMembership)
                db.dao().insertMembership(newMembership)
            }
        }
    }

    dialog.setNegativeButton("Отмена", null)
    dialog.show()
}

fun showConfirmDialog(context: Context, title: String, message: String, onConfirm: () -> Unit) {
    AlertDialog.Builder(context)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("Да") { _, _ -> onConfirm() }
        .setNegativeButton("Нет", null)
        .show()
}
