package com.smartmart.smartmart_backend.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.smartmart.smartmart_backend.common.dto.ApiResponse
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

/**
 * Phân quyền các tuyến công khai, khách hàng và quản trị viên.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 * @author Nguyễn Thanh Nhân
 */
@Configuration
@EnableWebSecurity
class SecurityConfig(private val jwtAuthenticationFilter: JwtAuthenticationFilter) {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement {
                it.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            }
            .exceptionHandling { handling ->
                handling.authenticationEntryPoint { _, response, _ ->
                    response.contentType = "application/json;charset=UTF-8"
                    response.status = HttpServletResponse.SC_UNAUTHORIZED

                    val apiResponse = ApiResponse<Nothing>(
                        success = false,
                        message = "Bạn cần đăng nhập để thực hiện chức năng này"
                    )

                    val json = ObjectMapper().writeValueAsString(apiResponse)
                    response.writer.write(json)
                }
            }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers(
                        "/api/auth/register",
                        "/api/auth/login"
                    ).permitAll()
                    .requestMatchers(
                        "/api/products/**",
                        "/api/health",
                        "/api/nhan/**"
                    ).permitAll()
                    .requestMatchers(
                        "/api/auth/logout",
                        "/api/users/**"
                    ).authenticated()
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers(
                        "/api/vouchers/**",
                        "/api/cart/**",
                        "/api/orders/**",
                        "/api/addresses/**"
                    ).hasRole("CUSTOMER")
                    .anyRequest().permitAll()
            }
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter::class.java
            )

        return http.build()
    }
}
