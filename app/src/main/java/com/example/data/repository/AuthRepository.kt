package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountStatus
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerAddressEntity
import com.example.data.local.MihogoDatabase
import com.example.data.local.SessionStore
import com.example.data.local.StaffProfileEntity
import com.example.data.local.StaffRole
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.domain.security.RoleGuard
import com.example.domain.util.PasswordHasher
import com.example.domain.util.PhoneNormalizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class AuthRepository(
    private val db: MihogoDatabase,
    private val sessionStore: SessionStore
) {
    private val userDao = db.userDao()
    private val staffProfileDao = db.staffProfileDao()
    private val addressDao = db.customerAddressDao()
    private val auditDao = db.auditAndSettingsDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSessionFlow: Flow<ActiveUserSession?> = sessionStore.sessionFlow.flatMapLatest { stored ->
        val uid = stored.userId ?: return@flatMapLatest flowOf(null)
        userDao.observeById(uid).flatMapLatest { user ->
            if (user == null) {
                flowOf(null)
            } else if (user.role == UserRole.STAFF) {
                staffProfileDao.observeByUserId(user.id).map { profile ->
                    ActiveUserSession(user = user, staffProfile = profile)
                }
            } else {
                flowOf(ActiveUserSession(user = user, staffProfile = null))
            }
        }
    }

    suspend fun registerCustomer(
        fullName: String,
        rawPhone: String,
        deliveryAddress: String,
        directions: String,
        password: String
    ): Result<ActiveUserSession> {
        val trimmedName = fullName.trim()
        if (trimmedName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your full name"))
        }
        val normalizedPhone = PhoneNormalizer.normalize(rawPhone).getOrElse {
            return Result.failure(it)
        }
        val addressTrimmed = deliveryAddress.trim()
        if (addressTrimmed.length < 4) {
            return Result.failure(IllegalArgumentException("Please enter your delivery address"))
        }
        PasswordHasher.validateStrength(password)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }

        if (userDao.getByPhone(normalizedPhone) != null) {
            return Result.failure(IllegalStateException("An account with $normalizedPhone already exists"))
        }

        val hashed = PasswordHasher.hash(password)
        val createdSession = db.withTransaction {
            val userId = userDao.insert(
                UserEntity(
                    fullName = trimmedName,
                    phoneNormalized = normalizedPhone,
                    passwordHash = hashed.hashBase64,
                    passwordSalt = hashed.saltBase64,
                    role = UserRole.CUSTOMER,
                    accountStatus = AccountStatus.ACTIVE
                )
            )
            addressDao.insert(
                CustomerAddressEntity(
                    customerId = userId,
                    label = "Home",
                    addressLine = addressTrimmed,
                    directions = directions.trim(),
                    isDefault = true
                )
            )
            auditDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = userId,
                    actorName = trimmedName,
                    actorRole = UserRole.CUSTOMER,
                    actionType = "CUSTOMER_REGISTERED",
                    targetEntity = "users",
                    targetId = userId.toString(),
                    details = "Customer registered with phone $normalizedPhone"
                )
            )
            val createdUser = userDao.getById(userId)!!
            ActiveUserSession(user = createdUser, staffProfile = null)
        }

        sessionStore.saveSession(createdSession.user.id)
        return Result.success(createdSession)
    }

    suspend fun registerStaff(
        fullName: String,
        rawPhone: String,
        staffRole: StaffRole,
        password: String
    ): Result<ActiveUserSession> {
        val trimmedName = fullName.trim()
        if (trimmedName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter staff full name"))
        }
        val normalizedPhone = PhoneNormalizer.normalize(rawPhone).getOrElse {
            return Result.failure(it)
        }
        PasswordHasher.validateStrength(password)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }

        if (userDao.getByPhone(normalizedPhone) != null) {
            return Result.failure(IllegalStateException("An account with $normalizedPhone is already registered"))
        }

        val hashed = PasswordHasher.hash(password)
        val session = db.withTransaction {
            val userId = userDao.insert(
                UserEntity(
                    fullName = trimmedName,
                    phoneNormalized = normalizedPhone,
                    passwordHash = hashed.hashBase64,
                    passwordSalt = hashed.saltBase64,
                    role = UserRole.STAFF,
                    accountStatus = AccountStatus.PENDING
                )
            )
            val profileId = staffProfileDao.insert(
                StaffProfileEntity(
                    userId = userId,
                    staffRole = staffRole,
                    assignedTasks = staffRole.defaultDuties()
                )
            )
            auditDao.insertAuditLog(
                AuditLogEntity(
                    actorUserId = userId,
                    actorName = trimmedName,
                    actorRole = UserRole.STAFF,
                    actionType = "STAFF_APPLIED",
                    targetEntity = "staff_profiles",
                    targetId = profileId.toString(),
                    details = "Staff application (${staffRole.label}) submitted; status set to PENDING"
                )
            )
            val createdUser = userDao.getById(userId)!!
            val profile = staffProfileDao.getByUserId(userId)
            ActiveUserSession(user = createdUser, staffProfile = profile)
        }

        sessionStore.saveSession(session.user.id)
        return Result.success(session)
    }

    suspend fun login(rawPhone: String, password: String): Result<ActiveUserSession> {
        val normalizedPhone = PhoneNormalizer.normalize(rawPhone).getOrElse {
            return Result.failure(it)
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your password"))
        }

        val user = userDao.getByPhone(normalizedPhone)
            ?: return Result.failure(IllegalArgumentException("Invalid phone number or password"))

        if (!PasswordHasher.verify(password, user.passwordHash, user.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Invalid phone number or password"))
        }

        val profile = if (user.role == UserRole.STAFF) {
            staffProfileDao.getByUserId(user.id)
        } else null

        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = user.id,
                actorName = user.fullName,
                actorRole = user.role,
                actionType = "USER_LOGIN",
                targetEntity = "users",
                targetId = user.id.toString(),
                details = "Logged in (${user.role}, status=${user.accountStatus})"
            )
        )

        sessionStore.saveSession(user.id)
        return Result.success(ActiveUserSession(user = user, staffProfile = profile))
    }

    suspend fun changePassword(
        userId: Long,
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        val user = userDao.getById(userId)
            ?: return Result.failure(IllegalStateException("User not found"))

        if (!PasswordHasher.verify(currentPassword, user.passwordHash, user.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect"))
        }
        PasswordHasher.validateStrength(newPassword)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }
        if (currentPassword == newPassword) {
            return Result.failure(IllegalArgumentException("New password must be different from current password"))
        }

        val hashed = PasswordHasher.hash(newPassword)
        userDao.update(
            user.copy(
                passwordHash = hashed.hashBase64,
                passwordSalt = hashed.saltBase64,
                updatedAt = System.currentTimeMillis()
            )
        )
        auditDao.insertAuditLog(
            AuditLogEntity(
                actorUserId = user.id,
                actorName = user.fullName,
                actorRole = user.role,
                actionType = "PASSWORD_CHANGED",
                targetEntity = "users",
                targetId = user.id.toString(),
                details = "Password updated for ${user.phoneNormalized}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateProfileName(userId: Long, newName: String): Result<Unit> {
        val user = RoleGuard.requireAuthenticated(userDao.getById(userId))
        val trimmed = newName.trim()
        if (trimmed.length < 2) {
            return Result.failure(IllegalArgumentException("Name must be at least 2 characters"))
        }
        userDao.update(user.copy(fullName = trimmed, updatedAt = System.currentTimeMillis()))
        return Result.success(Unit)
    }

    suspend fun logout(userId: Long?) {
        if (userId != null) {
            userDao.getById(userId)?.let { u ->
                auditDao.insertAuditLog(
                    AuditLogEntity(
                        actorUserId = u.id,
                        actorName = u.fullName,
                        actorRole = u.role,
                        actionType = "USER_LOGOUT",
                        targetEntity = "users",
                        targetId = u.id.toString(),
                        details = "Signed out cleanly"
                    )
                )
            }
        }
        sessionStore.clearSession()
    }
}
