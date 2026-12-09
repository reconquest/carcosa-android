package io.reconquest.carcosa.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.reconquest.carcosa.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.reconquest.carcosa.lib.Repo
import io.reconquest.carcosa.lib.Token
import io.reconquest.carcosa.ui.cyber.CyberTheme
import io.reconquest.carcosa.ui.cyber.fuzzyMatchPositions

@Composable
fun MainScreen(
    repos: List<Repo>,
    loading: Boolean,
    syncing: Boolean,
    error: String?,
    onReload: () -> Unit,
    onSync: () -> Unit,
    onAddRepo: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onUnlockRepo: (Repo) -> Unit,
    onCopyToken: (Token) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var visibleToken by remember { mutableStateOf<Token?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }

    CyberTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Repositories", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    Box {
                        TextButton(onClick = { menu = true }) { Text("Menu") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Connect repository") }, onClick = { menu = false; onAddRepo() })
                            DropdownMenuItem(text = { Text("Settings") }, onClick = { menu = false; onSettings() })
                            DropdownMenuItem(text = { Text("About") }, onClick = { menu = false; onAbout() })
                        }
                    }
                }
                if (repos.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (repos.any { !it.isLocked && !it.tokens.isNullOrEmpty() } || query.isNotEmpty()) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.weight(1f),
                                label = { Text("Search secret names") },
                                singleLine = true,
                                trailingIcon = if (query.isEmpty()) null else {
                                    { TextButton(onClick = { query = "" }) { Text("Clear") } }
                                },
                            )
                        }
                        TextButton(onClick = onSync, enabled = !syncing && !loading) {
                            Text(if (syncing) "Syncing…" else "Sync")
                        }
                    }
                }
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    if (repos.isEmpty()) TextButton(onClick = onReload) { Text("Retry") }
                }
                when {
                    loading -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Loading repositories…", Modifier.padding(vertical = 12.dp))
                    }
                    repos.isEmpty() && error == null -> Column(Modifier.padding(top = 40.dp)) {
                        Text("No repositories connected", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text("Connect a Carcosa repository to unlock its secrets.")
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onAddRepo) { Text("Connect repository") }
                    }
                    query.isNotBlank() && repos.isNotEmpty() -> {
                        val matches = repos.filterNot { it.isLocked }.mapNotNull { repo ->
                            val tokens = repo.tokens.orEmpty().filter { fuzzyMatchPositions(query, it.name.orEmpty()) != null }
                            if (tokens.isEmpty()) null else repo to tokens
                        }
                        if (matches.isEmpty()) Text("No matching secrets", Modifier.padding(vertical = 16.dp))
                        LazyColumn {
                            matches.forEach { (repo, tokens) ->
                                item { Text(repoAddress(repo), Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.titleMedium) }
                                items(tokens) { token ->
                                    SecretRow(token, { visibleToken = token }, { onCopyToken(token) })
                                }
                            }
                        }
                    }
                    repos.isNotEmpty() -> BoxWithConstraints(Modifier.fillMaxSize()) {
                        val wide = maxWidth >= 840.dp
                        val selected = repos.firstOrNull { it.id == selectedId } ?: repos.first()
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            LazyColumn(modifier = if (wide) Modifier.width(300.dp) else Modifier.fillMaxWidth()) {
                                repos.forEach { repo ->
                                    item {
                                        RepositoryHeader(repo, wide && repo.id == selected.id,
                                            if (wide) ({ selectedId = repo.id }) else null,
                                            onUnlock = { onUnlockRepo(repo) })
                                    }
                                    if (!wide && !repo.isLocked) {
                                        items(repo.tokens.orEmpty()) { token ->
                                            SecretRow(token, { visibleToken = token }, { onCopyToken(token) })
                                        }
                                    }
                                }
                            }
                            if (wide) {
                                LazyColumn(Modifier.weight(1f)) {
                                    item { Text(repoTitle(selected), Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.titleLarge) }
                                    if (selected.isLocked) item { Text("Unlock this repository to view its secrets.") }
                                    else items(selected.tokens.orEmpty()) { token ->
                                        SecretRow(token, { visibleToken = token }, { onCopyToken(token) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        visibleToken?.let { token ->
            AlertDialog(onDismissRequest = { visibleToken = null }, title = { Text(token.name.orEmpty()) },
                text = { Text(token.payload.orEmpty()) },
                confirmButton = { TextButton(onClick = { onCopyToken(token); visibleToken = null }) { Text("Copy") } },
                dismissButton = { TextButton(onClick = { visibleToken = null }) { Text("Close") } })
        }
    }
}

@Composable
private fun RepositoryHeader(repo: Repo, selected: Boolean, onSelect: (() -> Unit)?, onUnlock: () -> Unit) {
    val modifier = if (onSelect == null) Modifier else Modifier.clickable(onClick = onSelect)
    Row(modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(repoAddress(repo), style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            val count = repo.tokens.orEmpty().size
            val state = if (repo.isLocked) "Locked" else pluralStringResource(R.plurals.secret_count, count, count)
            val synced = repo.syncStat?.date?.takeIf { it.isNotBlank() }?.let { " · Synced $it" }.orEmpty()
            Text(state + synced, style = MaterialTheme.typography.bodySmall)
        }
        if (repo.isLocked) TextButton(onClick = onUnlock) { Text("Unlock") }
    }
    HorizontalDivider()
}

@Composable
private fun SecretRow(token: Token, onView: () -> Unit, onCopy: () -> Unit) {
    val name = token.name.orEmpty()
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val context = listOfNotNull(token.resource, token.login).filter { it.isNotBlank() }.joinToString(" · ")
        if (context.isNotEmpty()) Text(context, style = MaterialTheme.typography.bodySmall)
        Row {
            TextButton(onClick = onView, modifier = Modifier.semantics { contentDescription = "View $name" }) { Text("View") }
            TextButton(onClick = onCopy, modifier = Modifier.semantics { contentDescription = "Copy $name" }) { Text("Copy") }
        }
    }
}

private fun repoTitle(repo: Repo): String {
    return repo.name?.takeIf { it.isNotBlank() }
        ?: repo.config?.address?.takeIf { it.isNotBlank() }
        ?: repo.id?.takeIf { it.isNotBlank() }
        ?: "unknown-repo"
}

private fun repoAddress(repo: Repo): String {
    val config = repo.config
    val protocol = config?.protocol?.takeIf { it.isNotBlank() } ?: "git"
    val address = config?.address?.takeIf { it.isNotBlank() } ?: repoTitle(repo)
    return "$protocol://$address"
}
