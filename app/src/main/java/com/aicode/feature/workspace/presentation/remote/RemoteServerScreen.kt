package com.aicode.feature.workspace.presentation.remote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aicode.core.theme.Spacing
import com.aicode.feature.settings.presentation.component.SettingsDivider
import com.aicode.feature.settings.presentation.component.SettingsGroup
import com.aicode.feature.settings.presentation.component.settingsPageBackground
import com.aicode.feature.workspace.domain.model.RemoteConnection
import com.aicode.R
import compose.icons.FeatherIcons
import compose.icons.feathericons.ArrowLeft
import compose.icons.feathericons.Key
import compose.icons.feathericons.Plus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteServerScreen(
    viewModel: RemoteServerViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val connScrollState = rememberScrollState()
    var showAddConnectionDialog by remember { mutableStateOf(false) }
    var showHostKeysScreen by remember { mutableStateOf(false) }
    var connectionToEdit by remember { mutableStateOf<RemoteConnection?>(null) }
    var pendingDeleteConnection by remember { mutableStateOf<RemoteConnection?>(null) }

    Scaffold(
        containerColor = settingsPageBackground(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = settingsPageBackground(),
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = { Text(stringResource(R.string.remote_workspace_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(FeatherIcons.ArrowLeft, contentDescription = stringResource(R.string.common_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showHostKeysScreen = true }) {
                        Icon(FeatherIcons.Key, contentDescription = stringResource(R.string.ssh_host_key_settings_title))
                    }
                    IconButton(onClick = {
                        connectionToEdit = null
                        showAddConnectionDialog = true
                    }) {
                        Icon(FeatherIcons.Plus, contentDescription = stringResource(R.string.common_add))
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            if (uiState.connections.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.remote_no_connections),
                    desc = stringResource(R.string.remote_no_connections_desc),
                    onAdd = {
                        connectionToEdit = null
                        showAddConnectionDialog = true
                    }
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(connScrollState)
                        .padding(horizontal = Spacing.lg)
                ) {
                    SettingsGroup {
                        uiState.connections.forEachIndexed { index, conn ->
                            if (index > 0) {
                                SettingsDivider()
                            }
                            RemoteConnectionCard(
                                conn = conn,
                                onEdit = {
                                    connectionToEdit = it
                                    showAddConnectionDialog = true
                                },
                                onDelete = { pendingDeleteConnection = it }
                            )
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.error?.let { error ->
                Snackbar(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text(stringResource(R.string.common_close))
                        }
                    }
                ) {
                    Text(error)
                }
            }
        }
    }

    if (showHostKeysScreen) {
        HostKeysScreen(
            hostKeys = uiState.hostKeys,
            loginKeys = uiState.loginKeys,
            onAddLoginKey = { uri -> viewModel.addLoginKey(uri) },
            onRemoveHostKey = { host, port -> viewModel.removeHostKey(host, port) },
            onRemoveLoginKey = { id -> viewModel.removeLoginKey(id) },
            onNavigateBack = { showHostKeysScreen = false }
        )
        return
    }

    pendingDeleteConnection?.let { conn ->
        AlertDialog(
            onDismissRequest = { pendingDeleteConnection = null },
            title = { Text(stringResource(R.string.common_delete)) },
            text = { Text(stringResource(R.string.remote_delete_connection_confirm, conn.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteConnection(conn.id)
                    pendingDeleteConnection = null
                }) { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteConnection = null }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }

    if (showAddConnectionDialog) {
        AddRemoteConnectionDialog(
            initialConnection = connectionToEdit,
            loginKeys = uiState.loginKeys,
            pendingHostKey = uiState.pendingHostKey,
            onConfirmHostKey = { viewModel.confirmHostKey() },
            onRejectHostKey = { viewModel.rejectHostKey() },
            onDismiss = { showAddConnectionDialog = false },
            onAdd = { name, host, port, username, auth ->
                val editing = connectionToEdit
                if (editing != null) {
                    viewModel.updateConnection(editing.id, name, host, port, username, auth)
                } else {
                    viewModel.addConnection(name, host, port, username, auth)
                }
                showAddConnectionDialog = false
            },
            onTestConnection = { host, port, username, auth, onResult ->
                viewModel.testConnection(host, port, username, auth, onResult)
            }
        )
    }
}

/** 居中空态：标题 + 描述 + 添加按钮，样式与容器镜像空态一致。 */
@Composable
private fun EmptyState(
    title: String,
    desc: String,
    onAdd: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = desc,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.lg)
        )
        Button(onClick = onAdd) {
            Text(stringResource(R.string.common_add))
        }
    }
}
