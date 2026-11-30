package com.example.data.repository

import com.example.data.local.PasswordHasher
import com.example.data.local.StaffUserDao
import com.example.data.local.StaffUserEntity
import com.example.data.local.UserRole
import com.example.data.model.StaffUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: StaffUser) : AuthResult()
    data class Error(val code: AuthErrorCode) : AuthResult()
}

enum class AuthErrorCode {
    EMPTY_FIELDS,
    INVALID_CREDENTIALS,
    USER_DISABLED,
    USERNAME_EXISTS,
    ACCESS_DENIED,
    CANNOT_MODIFY_MAIN_ADMIN,
    PASSWORD_MISMATCH
}

class AuthUserRepository(
    private val staffUserDao: StaffUserDao,
    private val vaultFile: File? = null
) {
    fun observeUserCount(): Flow<Int> = staffUserDao.observeUserCount()

    fun observeMainAdminCount(): Flow<Int> = staffUserDao.observeMainAdminCount()

    fun observeAllUsers(): Flow<List<StaffUser>> =
        staffUserDao.observeAllUsers().map { list -> list.map { it.toStaffUser() } }

    fun observeVisibleUsers(actor: StaffUser): Flow<List<StaffUser>> =
        if (actor.role == UserRole.MAIN_ADMIN) {
            staffUserDao.observeAllUsers().map { list ->
                list.filter {
                    it.workspaceId == actor.workspaceId || it.safeRole == UserRole.CO_ADMIN
                }.map { it.toStaffUser() }
            }
        } else {
            staffUserDao.observeUsersForWorkspace(actor.workspaceId).map { list ->
                list.map { it.toStaffUser() }
            }
        }

    suspend fun getUserById(id: String): StaffUser? =
        staffUserDao.findById(id)?.toStaffUser()

    /**
     * Merges persisted staff credentials from internal vault backup into Room database
     * so usernames and passwords never disappear across updates or sign-outs unless explicitly deleted.
     */
    suspend fun restoreVaultIfEmpty() {
        val file = vaultFile ?: return
        val vaultUsers = withContext(Dispatchers.IO) {
            readVaultFromDisk(file)
        }
        val existingUsers = staffUserDao.getAllUsersOnce()
        val existingIds = existingUsers.map { it.id }.toSet()
        val existingUsernames = existingUsers.map { it.username.lowercase() }.toSet()
        val missingFromRoom = vaultUsers.filter {
            it.id !in existingIds && it.username.lowercase() !in existingUsernames
        }
        if (missingFromRoom.isNotEmpty()) {
            staffUserDao.upsertAll(missingFromRoom)
        }
        if (staffUserDao.getUserCount() > 0) {
            syncVaultToDisk()
        }
    }

    suspend fun setupMainAdmin(
        rawUsername: String,
        rawDisplayName: String,
        rawPassword: String
    ): AuthResult {
        val username = rawUsername.trim().take(64)
        val displayName = rawDisplayName.trim().take(80).ifBlank { username }
        val password = rawPassword
        if (username.isBlank() || password.isBlank()) {
            return AuthResult.Error(AuthErrorCode.EMPTY_FIELDS)
        }
        if (staffUserDao.getMainAdminCount() > 0) {
            return AuthResult.Error(AuthErrorCode.ACCESS_DENIED)
        }
        if (staffUserDao.findByUsername(username) != null) {
            return AuthResult.Error(AuthErrorCode.USERNAME_EXISTS)
        }

        val now = System.currentTimeMillis()
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val entity = StaffUserEntity(
            id = "admin_${UUID.randomUUID()}",
            workspaceId = "ws_main",
            workspaceName = displayName,
            username = username,
            displayName = displayName,
            passwordSalt = salt,
            passwordHash = hash,
            role = UserRole.MAIN_ADMIN.name,
            active = true,
            createdBy = "SYSTEM",
            createdAtMillis = now,
            updatedAtMillis = now
        )
        staffUserDao.upsert(entity)
        syncVaultToDisk()
        return AuthResult.Success(entity.toStaffUser())
    }

    suspend fun registerPublicAccount(
        rawUsername: String,
        rawDisplayName: String,
        rawWorkspaceName: String,
        rawPassword: String,
        confirmPassword: String
    ): AuthResult {
        val username = rawUsername.trim().take(64)
        val displayName = rawDisplayName.trim().take(80).ifBlank { username }
        val workspaceName = rawWorkspaceName.trim().take(80).ifBlank { displayName }
        if (username.isBlank() || rawPassword.isBlank() || confirmPassword.isBlank()) {
            return AuthResult.Error(AuthErrorCode.EMPTY_FIELDS)
        }
        if (rawPassword != confirmPassword) {
            return AuthResult.Error(AuthErrorCode.PASSWORD_MISMATCH)
        }
        if (staffUserDao.findByUsername(username) != null) {
            return AuthResult.Error(AuthErrorCode.USERNAME_EXISTS)
        }

        val now = System.currentTimeMillis()
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(rawPassword, salt)
        val entity = StaffUserEntity(
            id = "user_${UUID.randomUUID()}",
            workspaceId = "ws_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            workspaceName = workspaceName,
            username = username,
            displayName = displayName,
            passwordSalt = salt,
            passwordHash = hash,
            role = UserRole.CO_ADMIN.name,
            active = true,
            createdBy = "SELF",
            createdAtMillis = now,
            updatedAtMillis = now
        )
        staffUserDao.upsert(entity)
        syncVaultToDisk()
        return AuthResult.Success(entity.toStaffUser())
    }

    suspend fun login(rawUsername: String, rawPassword: String): AuthResult {
        val username = rawUsername.trim()
        if (username.isBlank() || rawPassword.isBlank()) {
            return AuthResult.Error(AuthErrorCode.EMPTY_FIELDS)
        }
        val entity = staffUserDao.findByUsername(username)
            ?: return AuthResult.Error(AuthErrorCode.INVALID_CREDENTIALS)
        if (!entity.active) {
            return AuthResult.Error(AuthErrorCode.USER_DISABLED)
        }
        val valid = PasswordHasher.verifyPassword(
            password = rawPassword,
            saltBase64 = entity.passwordSalt,
            expectedHashBase64 = entity.passwordHash
        )
        return if (valid) {
            AuthResult.Success(entity.toStaffUser())
        } else {
            AuthResult.Error(AuthErrorCode.INVALID_CREDENTIALS)
        }
    }

    suspend fun createUser(
        actor: StaffUser,
        rawUsername: String,
        rawDisplayName: String,
        rawPassword: String,
        role: UserRole,
        createIsolatedWorkspace: Boolean = false,
        rawWorkspaceName: String = ""
    ): AuthResult {
        if (!actor.role.canManageUsers) {
            return AuthResult.Error(AuthErrorCode.ACCESS_DENIED)
        }
        val username = rawUsername.trim()
        val displayName = rawDisplayName.trim().ifBlank { username }
        if (username.isBlank() || rawPassword.isBlank()) {
            return AuthResult.Error(AuthErrorCode.EMPTY_FIELDS)
        }
        if (staffUserDao.findByUsername(username) != null) {
            return AuthResult.Error(AuthErrorCode.USERNAME_EXISTS)
        }

        val assignedRole: UserRole
        val assignedWorkspaceId: String
        val assignedWorkspaceName: String

        if (actor.role == UserRole.MAIN_ADMIN && createIsolatedWorkspace) {
            assignedRole = UserRole.CO_ADMIN
            assignedWorkspaceId = "ws_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            assignedWorkspaceName = rawWorkspaceName.trim().ifBlank { displayName }
        } else if (actor.role == UserRole.MAIN_ADMIN) {
            assignedRole = if (role == UserRole.MAIN_ADMIN) UserRole.CO_ADMIN else role
            assignedWorkspaceId = actor.workspaceId.ifBlank { "ws_main" }
            assignedWorkspaceName = actor.workspaceName.ifBlank { actor.displayName }
        } else {
            // Workspace owners (CO_ADMIN) can create Admins (CO_ADMIN) and Accountants (USER)
            // ONLY inside their own workspace (never MAIN_ADMIN and never external isolated workspaces).
            assignedRole = if (role == UserRole.CO_ADMIN) UserRole.CO_ADMIN else UserRole.USER
            assignedWorkspaceId = actor.workspaceId
            assignedWorkspaceName = actor.workspaceName.ifBlank { actor.displayName }
        }

        val now = System.currentTimeMillis()
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(rawPassword, salt)
        val entity = StaffUserEntity(
            id = "staff_${UUID.randomUUID()}",
            workspaceId = assignedWorkspaceId,
            workspaceName = assignedWorkspaceName,
            username = username,
            displayName = displayName,
            passwordSalt = salt,
            passwordHash = hash,
            role = assignedRole.name,
            active = true,
            createdBy = actor.username,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        staffUserDao.upsert(entity)
        syncVaultToDisk()
        return AuthResult.Success(entity.toStaffUser())
    }

    suspend fun updateUser(
        actor: StaffUser,
        targetId: String,
        rawDisplayName: String,
        role: UserRole,
        active: Boolean,
        newPassword: String?,
        rawWorkspaceName: String? = null
    ): AuthResult {
        if (!actor.role.canManageUsers) {
            return AuthResult.Error(AuthErrorCode.ACCESS_DENIED)
        }
        val existing = staffUserDao.findById(targetId)
            ?: return AuthResult.Error(AuthErrorCode.INVALID_CREDENTIALS)

        if (existing.safeRole == UserRole.MAIN_ADMIN && actor.id != existing.id) {
            return AuthResult.Error(AuthErrorCode.CANNOT_MODIFY_MAIN_ADMIN)
        }

        if (actor.role != UserRole.MAIN_ADMIN) {
            if (existing.workspaceId != actor.workspaceId || existing.safeRole == UserRole.MAIN_ADMIN) {
                return AuthResult.Error(AuthErrorCode.ACCESS_DENIED)
            }
        }

        val effectiveRole = when {
            existing.safeRole == UserRole.MAIN_ADMIN -> UserRole.MAIN_ADMIN
            actor.role != UserRole.MAIN_ADMIN -> if (role == UserRole.CO_ADMIN) UserRole.CO_ADMIN else UserRole.USER
            existing.workspaceId != actor.workspaceId -> UserRole.CO_ADMIN
            role == UserRole.MAIN_ADMIN -> UserRole.CO_ADMIN
            else -> role
        }

        val effectiveActive = if (existing.safeRole == UserRole.MAIN_ADMIN) true else active
        val salt: String
        val hash: String
        if (!newPassword.isNullOrBlank()) {
            salt = PasswordHasher.generateSalt()
            hash = PasswordHasher.hashPassword(newPassword, salt)
        } else {
            salt = existing.passwordSalt
            hash = existing.passwordHash
        }

        val effectiveWorkspaceName = rawWorkspaceName?.trim()?.takeIf { it.isNotBlank() }
            ?: existing.workspaceName

        val updated = existing.copy(
            displayName = rawDisplayName.trim().ifBlank { existing.displayName },
            workspaceName = effectiveWorkspaceName,
            role = effectiveRole.name,
            active = effectiveActive,
            passwordSalt = salt,
            passwordHash = hash,
            updatedAtMillis = System.currentTimeMillis()
        )
        staffUserDao.upsert(updated)
        syncVaultToDisk()
        return AuthResult.Success(updated.toStaffUser())
    }

    suspend fun changeOwnPassword(
        userId: String,
        currentPassword: String,
        newPassword: String
    ): AuthResult {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            return AuthResult.Error(AuthErrorCode.EMPTY_FIELDS)
        }
        val existing = staffUserDao.findById(userId)
            ?: return AuthResult.Error(AuthErrorCode.INVALID_CREDENTIALS)
        val valid = PasswordHasher.verifyPassword(
            password = currentPassword,
            saltBase64 = existing.passwordSalt,
            expectedHashBase64 = existing.passwordHash
        )
        if (!valid) {
            return AuthResult.Error(AuthErrorCode.INVALID_CREDENTIALS)
        }
        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        val updated = existing.copy(
            passwordSalt = newSalt,
            passwordHash = newHash,
            updatedAtMillis = System.currentTimeMillis()
        )
        staffUserDao.upsert(updated)
        syncVaultToDisk()
        return AuthResult.Success(updated.toStaffUser())
    }

    suspend fun deleteUser(actor: StaffUser, targetId: String): AuthResult {
        if (!actor.role.canManageUsers) {
            return AuthResult.Error(AuthErrorCode.ACCESS_DENIED)
        }
        val existing = staffUserDao.findById(targetId)
            ?: return AuthResult.Error(AuthErrorCode.INVALID_CREDENTIALS)

        if (existing.safeRole == UserRole.MAIN_ADMIN || existing.id == actor.id) {
            return AuthResult.Error(AuthErrorCode.CANNOT_MODIFY_MAIN_ADMIN)
        }
        if (actor.role != UserRole.MAIN_ADMIN) {
            if (existing.workspaceId != actor.workspaceId || existing.safeRole == UserRole.MAIN_ADMIN) {
                return AuthResult.Error(AuthErrorCode.ACCESS_DENIED)
            }
        }
        staffUserDao.deleteById(targetId)
        syncVaultToDisk()
        return AuthResult.Success(existing.toStaffUser())
    }

    private suspend fun syncVaultToDisk() {
        val file = vaultFile ?: return
        val allUsers = staffUserDao.getAllUsersOnce()
        withContext(Dispatchers.IO) {
            try {
                file.parentFile?.let { if (!it.exists()) it.mkdirs() }
                val arr = JSONArray()
                allUsers.forEach { u ->
                    val obj = JSONObject().apply {
                        put("id", u.id)
                        put("workspaceId", u.workspaceId)
                        put("workspaceName", u.workspaceName)
                        put("username", u.username)
                        put("displayName", u.displayName)
                        put("passwordSalt", u.passwordSalt)
                        put("passwordHash", u.passwordHash)
                        put("role", u.role)
                        put("active", u.active)
                        put("createdBy", u.createdBy)
                        put("createdAtMillis", u.createdAtMillis)
                        put("updatedAtMillis", u.updatedAtMillis)
                    }
                    arr.put(obj)
                }
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(arr.toString(), Charsets.UTF_8)
                tmp.renameTo(file)
            } catch (_: Exception) {
                // Keep non-fatal if disk write fails transiently
            }
        }
    }

    private fun readVaultFromDisk(file: File): List<StaffUserEntity> {
        if (!file.exists()) return emptyList()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val username = obj.optString("username")
                    val hash = obj.optString("passwordHash")
                    val salt = obj.optString("passwordSalt")
                    if (id.isNotBlank() && username.isNotBlank() && hash.isNotBlank() && salt.isNotBlank()) {
                        add(
                            StaffUserEntity(
                                id = id,
                                workspaceId = obj.optString("workspaceId", "ws_main").ifBlank { "ws_main" },
                                workspaceName = obj.optString("workspaceName", ""),
                                username = username,
                                displayName = obj.optString("displayName", username),
                                passwordSalt = salt,
                                passwordHash = hash,
                                role = obj.optString("role", UserRole.USER.name),
                                active = obj.optBoolean("active", true),
                                createdBy = obj.optString("createdBy", "SYSTEM"),
                                createdAtMillis = obj.optLong("createdAtMillis", 0L),
                                updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun StaffUserEntity.toStaffUser() = StaffUser(
        id = id,
        workspaceId = workspaceId,
        workspaceName = workspaceName,
        username = username,
        displayName = displayName,
        role = safeRole,
        active = active,
        createdBy = createdBy,
        createdAtMillis = createdAtMillis
    )
}
