package com.smartmart.smartmart_backend.modules.auth

import com.smartmart.smartmart_backend.common.exception.DuplicateResourceException
import com.smartmart.smartmart_backend.common.exception.UnauthorizedException
import com.smartmart.smartmart_backend.config.JwtTokenProvider
import com.smartmart.smartmart_backend.modules.auth.dto.LoginRequest
import com.smartmart.smartmart_backend.modules.auth.dto.RegisterRequest
import com.smartmart.smartmart_backend.modules.auth.service.AuthService
import com.smartmart.smartmart_backend.modules.user.entity.User
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.security.crypto.password.PasswordEncoder

/**
 * Kiểm tra đăng ký và đăng nhập (SWA-9, SWA-10).
 *
 * @author Y Kyly Mlô
 */
@ExtendWith(MockitoExtension::class)
class AuthServiceTest {

    @Mock
    private lateinit var userRepository: UserRepository

    @Mock
    private lateinit var passwordEncoder: PasswordEncoder

    @Mock
    private lateinit var jwtTokenProvider: JwtTokenProvider

    @InjectMocks
    private lateinit var authService: AuthService

    private lateinit var sampleUser: User

    @BeforeEach
    fun setUp() {
        sampleUser = User(
            id = 1L,
            fullName = "Nguyen Van A",
            email = "nguyenvana@gmail.com",
            phone = "0912345678",
            passwordHash = "encoded_password",
            role = "CUSTOMER",
            isActive = true
        )
    }

    @Test
    fun registerValidAccount() {
        val request = RegisterRequest(
            fullName = "Nguyen Van A",
            email = "nguyenvana@gmail.com",
            phone = "0912345678",
            password = "password123",
            confirmPassword = "password123"
        )

        `when`(userRepository.existsByEmail("nguyenvana@gmail.com")).thenReturn(false)
        `when`(userRepository.existsByPhone("0912345678")).thenReturn(false)
        `when`(passwordEncoder.encode("password123")).thenReturn("encoded_password")
        `when`(userRepository.save(any(User::class.java))).thenReturn(sampleUser)

        val response = authService.register(request)

        assertNotNull(response)
        assertEquals(1L, response.userId)
        assertEquals("nguyenvana@gmail.com", response.email)
        verify(userRepository).save(any(User::class.java))
    }

    @Test
    fun rejectMismatchedConfirmation() {
        val request = RegisterRequest(
            fullName = "Nguyen Van A",
            email = "nguyenvana@gmail.com",
            phone = "0912345678",
            password = "password123",
            confirmPassword = "wrongpassword"
        )

        assertThrows(IllegalArgumentException::class.java) {
            authService.register(request)
        }

        verify(userRepository, never()).save(any(User::class.java))
    }

    @Test
    fun rejectDuplicateEmail() {
        val request = RegisterRequest(
            fullName = "Nguyen Van A",
            email = "nguyenvana@gmail.com",
            phone = "0912345678",
            password = "password123",
            confirmPassword = "password123"
        )

        `when`(userRepository.existsByEmail("nguyenvana@gmail.com")).thenReturn(true)

        assertThrows(DuplicateResourceException::class.java) {
            authService.register(request)
        }

        verify(userRepository, never()).save(any(User::class.java))
    }

    @Test
    fun returnTokenAfterLogin() {
        val request = LoginRequest(
            email = "nguyenvana@gmail.com",
            password = "password123"
        )

        `when`(userRepository.findByEmail("nguyenvana@gmail.com")).thenReturn(sampleUser)
        `when`(passwordEncoder.matches("password123", "encoded_password")).thenReturn(true)
        `when`(jwtTokenProvider.generateToken(sampleUser)).thenReturn("mock_jwt_token")

        val response = authService.login(request)

        assertNotNull(response)
        assertEquals("mock_jwt_token", response.token)
        assertEquals("nguyenvana@gmail.com", response.email)
    }

    @Test
    fun rejectIncorrectPassword() {
        val request = LoginRequest(
            email = "nguyenvana@gmail.com",
            password = "wrongpassword"
        )

        `when`(userRepository.findByEmail("nguyenvana@gmail.com")).thenReturn(sampleUser)
        `when`(passwordEncoder.matches("wrongpassword", "encoded_password")).thenReturn(false)

        assertThrows(UnauthorizedException::class.java) {
            authService.login(request)
        }
    }

    @Test
    fun rejectLockedAccount() {
        val lockedUser = User(
            id = 1L,
            fullName = "Nguyen Van A",
            email = "nguyenvana@gmail.com",
            phone = "0912345678",
            passwordHash = "encoded_password",
            role = "CUSTOMER",
            isActive = false
        )
        val request = LoginRequest(
            email = "nguyenvana@gmail.com",
            password = "password123"
        )

        `when`(userRepository.findByEmail("nguyenvana@gmail.com")).thenReturn(lockedUser)

        assertThrows(UnauthorizedException::class.java) {
            authService.login(request)
        }
    }
}
