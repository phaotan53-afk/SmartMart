package com.smartmart.smartmart_backend.config

import com.smartmart.smartmart_backend.modules.user.entity.User
import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import java.nio.charset.StandardCharsets
import java.util.Date
import javax.crypto.SecretKey
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/**
 * Phát hành và kiểm tra JWT cho phiên đăng nhập.
 *
 * @author Y Kyly Mlô
 */
@Component
class JwtTokenProvider(
    @Value("\${jwt.secret}")
    private val secretKey: String,

    @Value("\${jwt.expiration}")
    private val jwtExpirationMs: Long
) {

    private fun getSigningKey(): SecretKey {
        val keyBytes = secretKey.toByteArray(StandardCharsets.UTF_8)
        return Keys.hmacShaKeyFor(keyBytes)
    }

    fun generateToken(user: User): String {
        val now = Date()
        val expiryDate = Date(now.time + jwtExpirationMs)

        return Jwts.builder()
            .subject(user.email)
            .claim("userId", user.id)
            .claim("role", user.role)
            .issuedAt(now)
            .expiration(expiryDate)
            .signWith(getSigningKey())
            .compact()
    }

    fun getClaimsFromToken(token: String): Claims? = try {
        Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .payload
    } catch (_: Exception) {
        null
    }

    fun getEmailFromToken(token: String): String? = getClaimsFromToken(token)?.subject

    fun getRoleFromToken(token: String): String? = getClaimsFromToken(token)?.get("role", String::class.java)

    fun getUserIdFromToken(token: String): Long? =
        getClaimsFromToken(token)?.get("userId", Number::class.java)?.toLong()

    fun validateToken(token: String): Boolean {
        val claims = getClaimsFromToken(token) ?: return false
        val expiration = claims.expiration ?: return false
        return !expiration.before(Date())
    }
}
