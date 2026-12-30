package com.smartmart.smartmart_backend.modules.address

import com.smartmart.smartmart_backend.common.exception.DuplicateResourceException
import com.smartmart.smartmart_backend.common.exception.ResourceNotFoundException
import com.smartmart.smartmart_backend.modules.address.dto.AddressRequest
import com.smartmart.smartmart_backend.modules.address.entity.Address
import com.smartmart.smartmart_backend.modules.address.repository.AddressRepository
import com.smartmart.smartmart_backend.modules.address.service.AddressService
import com.smartmart.smartmart_backend.modules.order.repository.OrderRepository
import com.smartmart.smartmart_backend.modules.user.entity.User
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.anyLong
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension

/**
 * Kiểm tra quyền sở hữu và các quy tắc của sổ địa chỉ.
 *
 * @author Nguyễn Tấn Phao
 */
@ExtendWith(MockitoExtension::class)
class AddressServiceTest {

    @Mock
    private lateinit var addressRepository: AddressRepository

    @Mock
    private lateinit var userRepository: UserRepository

    @Mock
    private lateinit var orderRepository: OrderRepository

    @InjectMocks
    private lateinit var addressService: AddressService

    private lateinit var customer: User
    private lateinit var address: Address

    @BeforeEach
    fun setUp() {
        customer = User(
            id = 1L,
            fullName = "Nguyen Van A",
            email = "customer@example.com",
            phone = "0901234567",
            passwordHash = "encoded_password",
            role = "CUSTOMER",
            isActive = true
        )

        address = Address(
            addressId = 10L,
            user = customer,
            recipientName = "Nguyen Van A",
            phone = "0901234567",
            addressLine = "123 Nguyen Hue",
            ward = "Ben Nghe",
            district = "District 1",
            province = "Ho Chi Minh",
            isDefault = true
        )
    }

    private fun mockCustomer() {
        `when`(userRepository.findByEmail(customer.email))
            .thenReturn(customer)
    }

    private fun validRequest(isDefault: Boolean = false) = AddressRequest(
        recipientName = "Nguyen Van B",
        phone = "0909876543",
        addressLine = "456 Le Loi",
        ward = "Ben Thanh",
        district = "District 1",
        province = "Ho Chi Minh",
        isDefault = isDefault
    )

    @Test
    fun listCustomerAddresses() {
        mockCustomer()

        `when`(
            addressRepository.findAllByUserIdOrderByIsDefaultDescCreatedAtDesc(1L)
        ).thenReturn(listOf(address))

        val result = addressService.getAddresses(customer.email)

        assertEquals(1, result.size)
        assertEquals(10L, result[0].addressId)
        assertEquals("Nguyen Van A", result[0].recipientName)
        assertEquals("123 Nguyen Hue, Ben Nghe, District 1, Ho Chi Minh", result[0].fullAddress)
        assertTrue(result[0].isDefault)
    }

    @Test
    fun firstAddressBecomesDefault() {
        mockCustomer()

        `when`(addressRepository.existsByUserId(1L))
            .thenReturn(false)

        `when`(addressRepository.save(any(Address::class.java)))
            .thenAnswer { invocation ->
                val saved = invocation.getArgument<Address>(0)
                saved.addressId = 11L
                saved
            }

        val result = addressService.createAddress(
            customer.email,
            validRequest()
        )

        assertEquals(11L, result.addressId)
        assertTrue(result.isDefault)
        assertEquals("Nguyen Van B", result.recipientName)

        verify(addressRepository).save(any(Address::class.java))
    }

    @Test
    fun newDefaultReplacesPreviousAddress() {
        mockCustomer()

        `when`(addressRepository.existsByUserId(1L))
            .thenReturn(true)

        `when`(
            addressRepository.findAllByUserIdOrderByIsDefaultDescCreatedAtDesc(1L)
        ).thenReturn(listOf(address))

        `when`(addressRepository.save(any(Address::class.java)))
            .thenAnswer { invocation ->
                val saved = invocation.getArgument<Address>(0)
                if (saved.addressId == null) {
                    saved.addressId = 11L
                }
                saved
            }

        val result = addressService.createAddress(
            customer.email,
            validRequest(isDefault = true)
        )

        assertFalse(address.isDefault)
        assertTrue(result.isDefault)

        verify(addressRepository, times(2))
            .save(any(Address::class.java))
    }

    @Test
    fun rejectAccessToOtherCustomerAddress() {
        mockCustomer()

        `when`(
            addressRepository.findByAddressIdAndUserId(99L, 1L)
        ).thenReturn(null)

        assertThrows<ResourceNotFoundException> {
            addressService.getAddress(customer.email, 99L)
        }

        verify(addressRepository)
            .findByAddressIdAndUserId(99L, 1L)
    }

    @Test
    fun setDefaultAddress() {
        mockCustomer()

        val anotherAddress = Address(
            addressId = 11L,
            user = customer,
            recipientName = "Nguyen Van B",
            phone = "0909876543",
            addressLine = "456 Le Loi",
            district = "District 1",
            province = "Ho Chi Minh",
            isDefault = false
        )

        `when`(
            addressRepository.findByAddressIdAndUserId(11L, 1L)
        ).thenReturn(anotherAddress)

        `when`(
            addressRepository.findAllByUserIdOrderByIsDefaultDescCreatedAtDesc(1L)
        ).thenReturn(listOf(address, anotherAddress))

        `when`(addressRepository.save(any(Address::class.java)))
            .thenAnswer { invocation ->
                invocation.getArgument<Address>(0)
            }

        val result = addressService.setDefaultAddress(
            customer.email,
            11L
        )

        assertFalse(address.isDefault)
        assertTrue(anotherAddress.isDefault)
        assertEquals(11L, result.addressId)
        assertTrue(result.isDefault)
    }

    @Test
    fun rejectDeletingAddressUsedByOrder() {
        mockCustomer()

        `when`(
            addressRepository.findByAddressIdAndUserId(10L, 1L)
        ).thenReturn(address)

        `when`(orderRepository.existsByAddressAddressId(10L))
            .thenReturn(true)

        assertThrows<DuplicateResourceException> {
            addressService.deleteAddress(customer.email, 10L)
        }

        verify(addressRepository, never()).delete(any(Address::class.java))
    }

    @Test
    fun chooseRemainingAddressAfterDeletingDefault() {
        mockCustomer()

        val anotherAddress = Address(
            addressId = 11L,
            user = customer,
            recipientName = "Nguyen Van B",
            phone = "0909876543",
            addressLine = "456 Le Loi",
            district = "District 1",
            province = "Ho Chi Minh",
            isDefault = false
        )

        `when`(
            addressRepository.findByAddressIdAndUserId(10L, 1L)
        ).thenReturn(address)

        `when`(orderRepository.existsByAddressAddressId(10L))
            .thenReturn(false)

        `when`(
            addressRepository.findAllByUserIdOrderByIsDefaultDescCreatedAtDesc(1L)
        ).thenReturn(listOf(anotherAddress))

        addressService.deleteAddress(customer.email, 10L)

        assertTrue(anotherAddress.isDefault)

        verify(addressRepository).delete(address)
        verify(addressRepository).save(anotherAddress)
    }

    @Test
    fun rejectInactiveAccount() {
        val inactiveCustomer = User(
            id = 2L,
            fullName = "Inactive User",
            email = "inactive@example.com",
            phone = "0900000000",
            passwordHash = "encoded_password",
            role = "CUSTOMER",
            isActive = false
        )

        `when`(userRepository.findByEmail(inactiveCustomer.email))
            .thenReturn(inactiveCustomer)

        assertThrows<ResourceNotFoundException> {
            addressService.getAddresses(inactiveCustomer.email)
        }

        verify(addressRepository, never())
            .findAllByUserIdOrderByIsDefaultDescCreatedAtDesc(anyLong())
    }
}
