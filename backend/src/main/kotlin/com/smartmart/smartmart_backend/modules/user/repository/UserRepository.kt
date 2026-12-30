package com.smartmart.smartmart_backend.modules.user.repository

import com.smartmart.smartmart_backend.modules.user.entity.User
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu tài khoản người dùng.
 *
 * @author Y Kyly Mlô
 */
@Repository
interface UserRepository : JpaRepository<User, Long> {
    fun existsByEmail(email: String): Boolean
    fun existsByPhone(phone: String): Boolean
    fun findByEmail(email: String): User?
}
