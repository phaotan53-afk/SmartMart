package com.smartmart.smartmart_backend.modules.address.entity

import com.smartmart.smartmart_backend.modules.user.entity.User
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

/**
 * Địa chỉ nhận hàng trong hệ thống SmartMart.
 *
 * @author Y Kyly Mlô
 */
@Entity
@Table(name = "Addresses")
class Address(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AddressID")
    var addressId: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID", nullable = false)
    var user: User,

    @Column(name = "RecipientName", nullable = false, length = 100)
    var recipientName: String,

    @Column(name = "Phone", nullable = false, length = 20)
    var phone: String,

    @Column(name = "AddressLine", nullable = false, columnDefinition = "NVARCHAR(255)")
    var addressLine: String,

    @Column(name = "Ward", length = 100)
    var ward: String? = null,

    @Column(name = "District", nullable = false, length = 100)
    var district: String,

    @Column(name = "Province", nullable = false, length = 100)
    var province: String,

    @Column(name = "IsDefault", nullable = false)
    var isDefault: Boolean = false,

    @Column(name = "CreatedAt", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
) {
    fun getFullAddress(): String {
        val parts = mutableListOf<String>()
        parts.add(addressLine)
        if (!ward.isNullOrBlank()) parts.add(ward!!)
        parts.add(district)
        parts.add(province)
        return parts.joinToString(", ")
    }
}
