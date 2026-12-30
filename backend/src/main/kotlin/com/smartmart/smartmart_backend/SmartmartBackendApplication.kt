package com.smartmart.smartmart_backend

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

/**
 * Khởi động dịch vụ SmartMart và quét các mô-đun Spring.
 *
 * @author Nguyễn Tấn Phao
 */
@SpringBootApplication
class SmartmartBackendApplication

fun main(args: Array<String>) {
    runApplication<SmartmartBackendApplication>(*args)
}
