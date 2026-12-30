package com.smartmart.smartmart_backend.modules.user.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

/**
 * Tài khoản người dùng trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 */
@Entity
@Table(name = "Users")
class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UserID")
    val id: Long? = null,

    @Column(name = "FullName", nullable = false, columnDefinition = "NVARCHAR(100)")
    var fullName: String,

    @Column(name = "Email", nullable = false, unique = true, length = 150)
    var email: String,

    @Column(name = "Phone", nullable = true, length = 20)
    var phone: String,

    @Column(name = "PasswordHash", nullable = false, length = 255)
    var passwordHash: String,

    @Column(name = "Role", nullable = false, length = 30)
    var role: String = "CUSTOMER",

    @Column(name = "IsActive", nullable = false)
    var isActive: Boolean = true,

    @Column(name = "CreatedAt", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)
