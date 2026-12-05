
package com.example.smartmart.repository

import com.example.smartmart.service.productlist.ProductApi
import com.example.smartmart.model.Product

class ProductRepository {

    suspend fun getProducts(): List<Product> {
        return ProductApi.getProducts()
    }
}
