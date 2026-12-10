package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Config.JwtTokenProvider
import com.smartmart.smartmart_backend.Dto.LoginRequest
import com.smartmart.smartmart_backend.Dto.RegisterRequest
import com.smartmart.smartmart_backend.Entity.User
import com.smartmart.smartmart_backend.Exception.DuplicateResourceException
import com.smartmart.smartmart_backend.Exception.UnauthorizedException
import com.smartmart.smartmart_backend.Repository.UserRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.security.crypto.password.PasswordEncoder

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
    fun `dang ky thanh cong khi thong tin hop le`() {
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
    fun `dang ky that bai khi mat khau xac nhan khong khop`() {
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
    fun `dang ky that bai khi trung email`() {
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
    fun `dang nhap thanh cong tra ve token`() {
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
    fun `dang nhap that bai khi sai mat khau`() {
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
    fun `dang nhap that bai khi tai khoan bi khoa`() {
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
