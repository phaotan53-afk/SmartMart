package com.smartmart.smartmart_backend.Entity

import jakarta.persistence.*
import java.time.LocalDateTime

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
