package com.smartmart.smartmart_backend.modules.auth.service

import com.smartmart.smartmart_backend.common.exception.DuplicateResourceException
import com.smartmart.smartmart_backend.common.exception.UnauthorizedException
import com.smartmart.smartmart_backend.config.JwtTokenProvider
import com.smartmart.smartmart_backend.modules.auth.dto.LoginRequest
import com.smartmart.smartmart_backend.modules.auth.dto.LoginResponse
import com.smartmart.smartmart_backend.modules.auth.dto.RegisterRequest
import com.smartmart.smartmart_backend.modules.user.dto.UserResponse
import com.smartmart.smartmart_backend.modules.user.entity.User
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Kiểm tra thông tin đăng ký và xác thực tài khoản (SWA-9, SWA-10).
 *
 * @author Y Kyly Mlô
 */
@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider
) {
    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
        private val PHONE_REGEX = "^0\\d{9}$".toRegex()
    }

    @Transactional
    fun register(request: RegisterRequest): UserResponse {
        val cleanName = request.fullName.trim()
        val cleanEmail = request.email.trim().lowercase()
        val cleanPhone = request.phone.trim()

        require(cleanName.isNotEmpty()) { "Họ và tên không được để trống" }
        require(cleanEmail.matches(EMAIL_REGEX)) { "Địa chỉ email không đúng định dạng" }
        require(cleanPhone.matches(PHONE_REGEX)) { "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0" }
        require(request.password.length >= 6) { "Mật khẩu phải có ít nhất 6 ký tự" }
        require(request.password == request.confirmPassword) { "Mật khẩu xác nhận không khớp" }

        if (userRepository.existsByEmail(cleanEmail)) {
            throw DuplicateResourceException("Email này đã được sử dụng")
        }
        if (userRepository.existsByPhone(cleanPhone)) {
            throw DuplicateResourceException("Số điện thoại này đã được đăng ký")
        }

        val newUser = User(
            fullName = cleanName,
            email = cleanEmail,
            phone = cleanPhone,
            passwordHash = passwordEncoder.encode(request.password) ?: ""
        )
        val savedUser = userRepository.save(newUser)

        return UserResponse(
            userId = savedUser.id!!,
            fullName = savedUser.fullName,
            email = savedUser.email,
            phone = savedUser.phone,
            role = savedUser.role
        )
    }

    @Transactional(readOnly = true)
    fun login(request: LoginRequest): LoginResponse {
        val cleanEmail = request.email.trim().lowercase()
        val cleanPassword = request.password

        require(cleanEmail.isNotEmpty()) { "Email không được để trống" }
        require(cleanPassword.isNotEmpty()) { "Mật khẩu không được để trống" }

        val user = userRepository.findByEmail(cleanEmail)
            ?: throw UnauthorizedException("Email hoặc mật khẩu không chính xác")

        if (!user.isActive) {
            throw UnauthorizedException("Tài khoản của bạn đã bị khóa")
        }

        if (!passwordEncoder.matches(cleanPassword, user.passwordHash)) {
            throw UnauthorizedException("Email hoặc mật khẩu không chính xác")
        }

        val token = jwtTokenProvider.generateToken(user)

        return LoginResponse(
            token = token,
            userId = user.id!!,
            fullName = user.fullName,
            email = user.email,
            role = user.role
        )
    }
}
