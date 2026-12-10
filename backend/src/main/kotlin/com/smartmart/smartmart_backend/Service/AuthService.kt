package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Config.JwtTokenProvider
import com.smartmart.smartmart_backend.Dto.LoginRequest
import com.smartmart.smartmart_backend.Dto.LoginResponse
import com.smartmart.smartmart_backend.Dto.RegisterRequest
import com.smartmart.smartmart_backend.Dto.UserResponse
import com.smartmart.smartmart_backend.Entity.User
import com.smartmart.smartmart_backend.Exception.DuplicateResourceException
import com.smartmart.smartmart_backend.Exception.UnauthorizedException
import com.smartmart.smartmart_backend.Repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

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

        // 1. Kiểm tra dữ liệu đầu vào
        require(cleanName.isNotEmpty()) { "Họ và tên không được để trống" }
        require(cleanEmail.matches(EMAIL_REGEX)) { "Địa chỉ email không đúng định dạng" }
        require(cleanPhone.matches(PHONE_REGEX)) { "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0" }
        require(request.password.length >= 6) { "Mật khẩu phải có ít nhất 6 ký tự" }
        require(request.password == request.confirmPassword) { "Mật khẩu xác nhận không khớp" }

        // 2. Kiểm tra trùng lặp tài khoản
        if (userRepository.existsByEmail(cleanEmail)) {
            throw DuplicateResourceException("Email này đã được sử dụng")
        }
        if (userRepository.existsByPhone(cleanPhone)) {
            throw DuplicateResourceException("Số điện thoại này đã được đăng ký")
        }

        // 3. Mã hóa mật khẩu và lưu xuống SQL Server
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

        // 1. Kiểm tra dữ liệu đầu vào
        require(cleanEmail.isNotEmpty()) { "Email không được để trống" }
        require(cleanPassword.isNotEmpty()) { "Mật khẩu không được để trống" }

        // 2. Tìm người dùng theo email
        val user = userRepository.findByEmail(cleanEmail)
            ?: throw UnauthorizedException("Email hoặc mật khẩu không chính xác")

        // 3. Kiểm tra trạng thái kích hoạt tài khoản
        if (!user.isActive) {
            throw UnauthorizedException("Tài khoản của bạn đã bị khóa")
        }

        // 4. Đối chiếu mật khẩu
        if (!passwordEncoder.matches(cleanPassword, user.passwordHash)) {
            throw UnauthorizedException("Email hoặc mật khẩu không chính xác")
        }

        // 5. Sinh JWT Token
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
