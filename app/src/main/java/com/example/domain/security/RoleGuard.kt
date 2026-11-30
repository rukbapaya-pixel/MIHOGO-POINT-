package com.example.domain.security

import com.example.data.local.AccountStatus
import com.example.data.local.StaffRole
import com.example.data.local.UserEntity
import com.example.data.local.UserRole

object RoleGuard {
    fun requireAuthenticated(user: UserEntity?): UserEntity {
        if (user == null) {
            throw SecurityException("Authentication required. Please log in.")
        }
        if (user.accountStatus == AccountStatus.PENDING) {
            throw SecurityException("Account pending Admin approval. Access restricted.")
        }
        if (user.accountStatus == AccountStatus.SUSPENDED) {
            throw SecurityException("Account suspended. Contact Payar (Admin).")
        }
        if (user.accountStatus == AccountStatus.REJECTED) {
            throw SecurityException("Account application was rejected.")
        }
        return user
    }

    fun requireRole(user: UserEntity?, vararg allowedRoles: UserRole): UserEntity {
        val activeUser = requireAuthenticated(user)
        if (activeUser.role !in allowedRoles) {
            throw SecurityException("Access denied for role ${activeUser.role}. Required: ${allowedRoles.joinToString()}")
        }
        return activeUser
    }

    fun requireAdmin(user: UserEntity?): UserEntity = requireRole(user, UserRole.ADMIN)

    fun requireStaffRole(
        user: UserEntity?,
        actualStaffRole: StaffRole?,
        vararg allowedStaffRoles: StaffRole
    ) {
        val active = requireRole(user, UserRole.STAFF)
        if (actualStaffRole == null || actualStaffRole !in allowedStaffRoles) {
            throw SecurityException("Staff role ${actualStaffRole ?: "NONE"} not authorized for this action (${active.fullName}).")
        }
    }

    fun requireOwnershipOrAdmin(user: UserEntity?, resourceOwnerId: Long): UserEntity {
        val active = requireAuthenticated(user)
        if (active.role != UserRole.ADMIN && active.id != resourceOwnerId) {
            throw SecurityException("Unauthorized access to another user's private record.")
        }
        return active
    }
}
