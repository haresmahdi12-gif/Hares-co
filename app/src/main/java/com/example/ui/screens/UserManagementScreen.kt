package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserRole
import com.example.data.model.StaffUser
import com.example.data.repository.AuthErrorCode
import com.example.data.repository.AuthResult
import com.example.i18n.AppStrings
import com.example.ui.components.UserEditorDialog
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.DebitCrimson
import com.example.ui.theme.DebitCrimsonBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserManagementScreen(
    strings: AppStrings,
    currentStaff: StaffUser?,
    allUsers: List<StaffUser>,
    onBack: () -> Unit,
    onCreateUser: (
        username: String,
        displayName: String,
        password: String,
        role: UserRole,
        createIsolatedWorkspace: Boolean,
        workspaceName: String,
        onComplete: (AuthResult) -> Unit
    ) -> Unit,
    onUpdateUser: (
        targetId: String,
        displayName: String,
        role: UserRole,
        active: Boolean,
        newPassword: String?,
        workspaceName: String?,
        onComplete: (AuthResult) -> Unit
    ) -> Unit,
    onDeleteUser: (targetId: String, onComplete: (AuthResult) -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    if (currentStaff == null || !currentStaff.role.canManageUsers) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.accessDeniedAdminsOnly,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        return
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<StaffUser?>(null) }
    var dialogError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        if (currentStaff.role == UserRole.CO_ADMIN && currentStaff.workspaceName.isNotBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Business,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = currentStaff.workspaceName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.myAccountantsLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    dialogError = null
                    showCreateDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("add_staff_user_button")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.addUserButton, fontWeight = FontWeight.Bold)
            }
        }

        items(allUsers, key = { it.id }) { user ->
            val roleLabel = when (user.role) {
                UserRole.MAIN_ADMIN -> strings.roleMainAdmin
                UserRole.CO_ADMIN -> strings.roleCoAdmin
                UserRole.USER -> strings.roleAccountant
            }
            val isIsolatedOwner = user.workspaceId != "ws_main" && user.role == UserRole.CO_ADMIN
            val canModifyTarget = when (currentStaff.role) {
                UserRole.MAIN_ADMIN -> user.role != UserRole.MAIN_ADMIN || user.id == currentStaff.id
                UserRole.CO_ADMIN -> user.id == currentStaff.id || (user.workspaceId == currentStaff.workspaceId && user.role != UserRole.MAIN_ADMIN)
                UserRole.USER -> false
            }
            val canDeleteTarget = when (currentStaff.role) {
                UserRole.MAIN_ADMIN -> user.role != UserRole.MAIN_ADMIN && user.id != currentStaff.id
                UserRole.CO_ADMIN -> user.id != currentStaff.id && user.workspaceId == currentStaff.workspaceId && user.role != UserRole.MAIN_ADMIN
                UserRole.USER -> false
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            isIsolatedOwner -> Icons.Rounded.Business
                            user.role.canManageUsers -> Icons.Rounded.AdminPanelSettings
                            else -> Icons.Rounded.Person
                        },
                        contentDescription = null,
                        tint = if (user.role.canManageUsers) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = roleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (user.workspaceName.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = user.workspaceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                color = if (user.active) CreditEmeraldBg else DebitCrimsonBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (user.active) strings.statusApproved else strings.deleteLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (user.active) CreditEmerald else DebitCrimson,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (canModifyTarget) {
                        IconButton(
                            onClick = {
                                dialogError = null
                                editingUser = user
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.editLabel)
                        }
                    }
                    if (canDeleteTarget) {
                        IconButton(
                            onClick = {
                                onDeleteUser(user.id) {}
                            }
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deleteLabel,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        UserEditorDialog(
            strings = strings,
            actorRole = currentStaff.role,
            actorWorkspaceName = currentStaff.workspaceName,
            errorMessage = dialogError,
            onDismiss = { showCreateDialog = false },
            onSave = { username, displayName, password, role, _, createIsolatedWorkspace, workspaceName ->
                onCreateUser(
                    username,
                    displayName,
                    password,
                    role,
                    createIsolatedWorkspace,
                    workspaceName
                ) { result ->
                    when (result) {
                        is AuthResult.Success -> showCreateDialog = false
                        is AuthResult.Error -> {
                            dialogError = when (result.code) {
                                AuthErrorCode.USERNAME_EXISTS -> "${strings.usernameLabel}!"
                                AuthErrorCode.EMPTY_FIELDS -> strings.loginErrorEmpty
                                else -> strings.accessDeniedAdminsOnly
                            }
                        }
                    }
                }
            }
        )
    }

    editingUser?.let { target ->
        UserEditorDialog(
            strings = strings,
            actorRole = currentStaff.role,
            actorWorkspaceName = currentStaff.workspaceName,
            initialUser = target,
            errorMessage = dialogError,
            onDismiss = { editingUser = null },
            onSave = { _, displayName, password, role, active, _, workspaceName ->
                onUpdateUser(
                    target.id,
                    displayName,
                    role,
                    active,
                    password.takeIf { it.isNotBlank() },
                    workspaceName.takeIf { it.isNotBlank() }
                ) { result ->
                    when (result) {
                        is AuthResult.Success -> editingUser = null
                        is AuthResult.Error -> dialogError = strings.accessDeniedAdminsOnly
                    }
                }
            }
        )
    }
}

