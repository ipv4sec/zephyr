package com.aicode.feature.workspace.presentation.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.aicode.core.ui.AppTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicode.feature.settings.presentation.component.rememberSheetFlingFix
import com.aicode.core.container.SshLoginKey
import com.aicode.feature.workspace.domain.model.RemoteConnection
import com.aicode.feature.workspace.domain.remote.RemoteAuth
import com.aicode.R
import compose.icons.FeatherIcons
import compose.icons.feathericons.Check
import compose.icons.feathericons.Eye
import compose.icons.feathericons.EyeOff

/** 弹窗内统一输入框：使用全局 AppTextField 组件。 */
@Composable
private fun SheetOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable (() -> Unit)?,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    placeholder: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        labelComposable = label,
        singleLine = singleLine,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        placeholderComposable = placeholder,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation
    )
}

/** 弹窗顶部居中标题：与容器镜像弹窗一致的结构。 */
@Composable
private fun SheetTitle(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.size(36.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.size(36.dp))
    }
}

/** 紧凑分段选择器：样式与 MCP 编辑弹窗的分段控件一致（无额外外边距）。 */
@Composable
private fun CompactSegments(
    selected: Int,
    onSelect: (Int) -> Unit,
    tabs: List<String>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                RoundedCornerShape(12.dp)
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 弹窗底部固定保存按钮：全宽 44dp + Check 图标 + 加粗文字，样式与 MCP 编辑弹窗一致。 */
@Composable
private fun SheetSaveButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(FeatherIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRemoteConnectionDialog(
    initialConnection: RemoteConnection? = null,
    loginKeys: List<SshLoginKey> = emptyList(),
    pendingHostKey: PendingHostKeyConfirmation? = null,
    onConfirmHostKey: () -> Unit = {},
    onRejectHostKey: () -> Unit = {},
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, RemoteAuth) -> Unit,
    onTestConnection: (String, String, String, RemoteAuth, (Boolean, String) -> Unit) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember(initialConnection) { mutableStateOf(initialConnection?.name ?: "") }
    var host by remember(initialConnection) { mutableStateOf(initialConnection?.host ?: "") }
    var port by remember(initialConnection) { mutableStateOf(initialConnection?.port?.toString() ?: "22") }
    var username by remember(initialConnection) { mutableStateOf(initialConnection?.username ?: "") }
    var password by remember(initialConnection) { mutableStateOf(initialConnection?.password ?: "") }
    var passwordVisible by remember { mutableStateOf(false) }
    var passphraseVisible by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var authMethod by remember(initialConnection) { mutableStateOf(if (initialConnection?.authType == "key") 1 else 0) }
    var selectedKeyId by remember(initialConnection) {
        mutableStateOf(initialConnection?.authData?.let { path -> loginKeys.firstOrNull { it.path == path }?.id } ?: "")
    }
    var passphrase by remember(initialConnection) { mutableStateOf(initialConnection?.passphrase ?: "") }
    var keyExpanded by remember { mutableStateOf(false) }

    val currentAuth: RemoteAuth = when {
        authMethod == 1 -> loginKeys.firstOrNull { it.id == selectedKeyId }
            ?.let { RemoteAuth.PrivateKey(it.path, passphrase.ifBlank { null }) }
            ?: RemoteAuth.Password("")
        else -> RemoteAuth.Password(password)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val flingFix = rememberSheetFlingFix(sheetState)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets(0.dp) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = screenHeight * 0.88f)
        ) {
            SheetTitle(
                text = if (initialConnection != null) stringResource(R.string.remote_edit_connection) else stringResource(R.string.remote_add_connection)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(flingFix)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SheetOutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.remote_connection_name_hint)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    SheetOutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text(stringResource(R.string.remote_host_address)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    SheetOutlinedTextField(value = port, onValueChange = { port = it.filter { char -> char.isDigit() }.take(5) }, label = { Text(stringResource(R.string.remote_port)) }, modifier = Modifier.fillMaxWidth())
                    SheetOutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(stringResource(R.string.common_username)) }, modifier = Modifier.fillMaxWidth())

                    CompactSegments(
                        selected = authMethod,
                        onSelect = { authMethod = it },
                        tabs = listOf(
                            stringResource(R.string.remote_auth_password),
                            stringResource(R.string.remote_auth_key)
                        )
                    )

                    if (authMethod == 1) {
                        ExposedDropdownMenuBox(
                            expanded = keyExpanded,
                            onExpandedChange = { keyExpanded = !keyExpanded }
                        ) {
                            val selectedKeyName = loginKeys.firstOrNull { it.id == selectedKeyId }?.name
                                ?: stringResource(R.string.remote_select_key)
                            SheetOutlinedTextField(
                                value = selectedKeyName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.remote_login_key)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = keyExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = keyExpanded,
                                onDismissRequest = { keyExpanded = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                if (loginKeys.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.remote_no_keys_hint)) },
                                        onClick = { keyExpanded = false }
                                    )
                                }
                                loginKeys.forEach { key ->
                                    DropdownMenuItem(
                                        text = { Text(key.name) },
                                        onClick = {
                                            selectedKeyId = key.id
                                            keyExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        SheetOutlinedTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            label = { Text(stringResource(R.string.remote_key_passphrase)) },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = if (passphraseVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                val image = if (passphraseVisible) FeatherIcons.Eye else FeatherIcons.EyeOff
                                IconButton(onClick = { passphraseVisible = !passphraseVisible }) {
                                    Icon(image, stringResource(R.string.remote_toggle_password), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        )
                    } else {
                        SheetOutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(R.string.remote_password)) },
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                val image = if (passwordVisible) FeatherIcons.Eye else FeatherIcons.EyeOff
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(image, stringResource(R.string.remote_toggle_password), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            isTesting = true
                            onTestConnection(host, port, username, currentAuth) { success, msg ->
                                isTesting = false
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isTesting && host.isNotBlank() && username.isNotBlank() &&
                            (authMethod == 0 || selectedKeyId.isNotEmpty())
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.remote_test_connection))
                        }
                    }

                }
            }

            SheetSaveButton(
                text = stringResource(if (initialConnection != null) R.string.common_save else R.string.common_add),
                enabled = name.isNotBlank() && host.isNotBlank() && username.isNotBlank() &&
                    (authMethod == 0 || selectedKeyId.isNotEmpty()),
                onClick = {
                    onAdd(name, host, port, username, currentAuth)
                }
            )

            // 主机密钥确认：独立弹窗，覆盖在编辑弹窗之上（首次连接/指纹变化时由测试连通性触发）
            pendingHostKey?.let { pending ->
                AlertDialog(
                    onDismissRequest = onRejectHostKey,
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = {
                        Text(
                            stringResource(
                                if (pending.changed) R.string.ssh_host_key_changed_title
                                else R.string.ssh_host_key_confirm_title
                            )
                        )
                    },
                    text = {
                        Text(
                            "${pending.host}:${pending.port}\n${pending.keyType}\n" +
                                stringResource(R.string.ssh_host_key_fingerprint_value, pending.fingerprint)
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onConfirmHostKey()
                                // 确认后立即重测：指纹已保存，此次应直接连通
                                isTesting = true
                                onTestConnection(host, port, username, currentAuth) { success, msg ->
                                    isTesting = false
                                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                        ) {
                            Text(stringResource(R.string.ssh_host_key_trust))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onRejectHostKey) {
                            Text(stringResource(R.string.ssh_host_key_reject))
                        }
                    }
                )
            }
        }
    }
}
