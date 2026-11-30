package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserRole
import com.example.data.model.StaffUser
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.theme.CreditEmerald
import com.example.ui.theme.CreditEmeraldBg
import com.example.ui.theme.OfflineAmber
import com.example.ui.theme.OfflineAmberBg
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun HaresTopBar(
    strings: AppStrings,
    currentLanguage: AppLanguage,
    staffUser: StaffUser?,
    isOnline: Boolean,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    isFirebaseSignedIn: Boolean,
    subtitle: String? = null,
    showBack: Boolean = false,
    onBackClick: () -> Unit = {},
    onTutorialClick: () -> Unit = {},
    onLanguageSelected: (AppLanguage) -> Unit = {},
    onSyncStatusClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onUserManagementClick: () -> Unit = {},
    onExportPdfClick: () -> Unit = {},
    onExportExcelClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {}
) {
    var langExpanded by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val statusColor by animateColorAsState(
        targetValue = when {
            !isOnline || pendingSyncCount > 0 || isSyncing -> OfflineAmber
            isFirebaseSignedIn -> CreditEmerald
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        label = "syncStatusColor"
    )
    val statusBg by animateColorAsState(
        targetValue = when {
            !isOnline || pendingSyncCount > 0 || isSyncing -> OfflineAmberBg
            isFirebaseSignedIn -> CreditEmeraldBg
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        label = "syncStatusBg"
    )
    val statusIcon = when {
        !isOnline -> Icons.Rounded.CloudOff
        isSyncing || pendingSyncCount > 0 -> Icons.Rounded.CloudSync
        isFirebaseSignedIn -> Icons.Rounded.CloudDone
        else -> Icons.Rounded.CloudOff
    }
    val statusText = when {
        !isOnline && pendingSyncCount > 0 -> "${strings.offlinePendingBadge} ($pendingSyncCount)"
        !isOnline -> strings.offlineBadge
        isSyncing -> strings.syncingBadge
        isFirebaseSignedIn && pendingSyncCount == 0 -> strings.onlineSyncedBadge
        pendingSyncCount > 0 -> "${strings.offlinePendingBadge} ($pendingSyncCount)"
        else -> strings.localOnlyBadge
    }

    val roleLabel = when (staffUser?.role) {
        UserRole.MAIN_ADMIN -> strings.roleMainAdmin
        UserRole.CO_ADMIN -> strings.roleCoAdmin
        UserRole.USER -> strings.roleRegularUser
        null -> ""
    }

    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (showBack) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_bar_back_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.backLabel,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Column {
                        Text(
                            text = strings.appBrand,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("hares_co_header")
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Tutorial Help Pill Button
                    IconButton(
                        onClick = onTutorialClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("top_bar_tutorial_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = strings.tutorialHelpDesc,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Language selector pill
                    Box {
                        Surface(
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { langExpanded = true }
                                .testTag("top_bar_language_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = currentLanguage.nativeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = langExpanded,
                            onDismissRequest = { langExpanded = false }
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = lang.nativeName,
                                            fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal,
                                            color = if (lang == currentLanguage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        langExpanded = false
                                        onLanguageSelected(lang)
                                    }
                                )
                            }
                        }
                    }

                    // Sync / offline badge
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSyncStatusClick)
                            .testTag("sync_status_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = statusText,
                                tint = statusColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Overflow / Staff Menu
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_bar_menu_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = strings.signOut,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (staffUser != null) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = "${staffUser.displayName} (@${staffUser.username})",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = roleLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    onClick = {},
                                    enabled = false
                                )
                                HorizontalDivider()
                            }

                            DropdownMenuItem(
                                text = { Text(strings.profileTitle) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onProfileClick()
                                }
                            )

                            if (staffUser?.role?.canManageUsers == true) {
                                DropdownMenuItem(
                                    text = { Text(strings.userManagement) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ManageAccounts, contentDescription = null)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onUserManagementClick()
                                    }
                                )
                            }

                            DropdownMenuItem(
                                text = { Text(strings.exportPdf) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExportPdfClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.exportExcel) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.TableChart, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onExportExcelClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.cloudSyncTitle) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSyncStatusClick()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = strings.signOut,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSignOutClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
