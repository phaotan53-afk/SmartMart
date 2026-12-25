
package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Dto.AddressRequest
import com.smartmart.smartmart_backend.Entity.Address
import com.smartmart.smartmart_backend.Entity.User
import com.smartmart.smartmart_backend.Exception.DuplicateResourceException
import com.smartmart.smartmart_backend.Exception.ResourceNotFoundException
import com.smartmart.smartmart_backend.Repository.AddressRepository
import com.smartmart.smartmart_backend.Repository.OrderRepository
import com.smartmart.smartmart_backend.Repository.UserRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension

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

    private fun validRequest(
        isDefault: Boolean = false
    ) = AddressRequest(
        recipientName = "Nguyen Van B",
        phone = "0909876543",
        addressLine = "456 Le Loi",
        ward = "Ben Thanh",
        district = "District 1",
        province = "Ho Chi Minh",
        isDefault = isDefault
    )

    @Test
    fun `lay danh sach dia chi cua khach hang thanh cong`() {
        mockCustomer()

        `when`(
            addressRepository.findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(1L)
        ).thenReturn(listOf(address))

        val result = addressService.getAddresses(customer.email)

        assertEquals(1, result.size)
        assertEquals(10L, result[0].addressId)
        assertEquals("Nguyen Van A", result[0].recipientName)
        assertEquals("123 Nguyen Hue, Ben Nghe, District 1, Ho Chi Minh", result[0].fullAddress)
        assertTrue(result[0].isDefault)
    }

    @Test
    fun `tao dia chi dau tien tu dong dat lam mac dinh`() {
        mockCustomer()

        `when`(addressRepository.existsByUser_Id(1L))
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
    fun `tao dia chi mac dinh moi se bo mac dinh dia chi cu`() {
        mockCustomer()

        `when`(addressRepository.existsByUser_Id(1L))
            .thenReturn(true)

        `when`(
            addressRepository.findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(1L)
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
    fun `khong cho phep truy cap dia chi cua nguoi khac`() {
        mockCustomer()

        `when`(
            addressRepository.findByAddressIdAndUser_Id(99L, 1L)
        ).thenReturn(null)

        assertThrows<ResourceNotFoundException> {
            addressService.getAddress(customer.email, 99L)
        }

        verify(addressRepository)
            .findByAddressIdAndUser_Id(99L, 1L)
    }

    @Test
    fun `dat dia chi khac lam mac dinh thanh cong`() {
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
            addressRepository.findByAddressIdAndUser_Id(11L, 1L)
        ).thenReturn(anotherAddress)

        `when`(
            addressRepository.findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(1L)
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
    fun `khong xoa dia chi da duoc su dung trong don hang`() {
        mockCustomer()

        `when`(
            addressRepository.findByAddressIdAndUser_Id(10L, 1L)
        ).thenReturn(address)

        `when`(orderRepository.existsByAddress_AddressId(10L))
            .thenReturn(true)

        assertThrows<DuplicateResourceException> {
            addressService.deleteAddress(customer.email, 10L)
        }

        verify(addressRepository, never()).delete(any(Address::class.java))
    }

    @Test
    fun `xoa dia chi mac dinh thi chon dia chi con lai lam mac dinh`() {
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
            addressRepository.findByAddressIdAndUser_Id(10L, 1L)
        ).thenReturn(address)

        `when`(orderRepository.existsByAddress_AddressId(10L))
            .thenReturn(false)

        `when`(
            addressRepository.findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(1L)
        ).thenReturn(listOf(anotherAddress))

        addressService.deleteAddress(customer.email, 10L)

        assertTrue(anotherAddress.isDefault)

        verify(addressRepository).delete(address)
        verify(addressRepository).save(anotherAddress)
    }

    @Test
    fun `tu choi tai khoan khong hoat dong`() {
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
            .findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(anyLong())
    }
}