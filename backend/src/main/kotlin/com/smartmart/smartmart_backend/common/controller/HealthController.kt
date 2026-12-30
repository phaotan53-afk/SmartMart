package com.smartmart.smartmart_backend.common.controller

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Cung cấp trạng thái hoạt động của dịch vụ.
 *
 * @author Nguyễn Tấn Phao
 */
@RestController
class HealthController {

    @GetMapping("/api/health")
    fun health(): Map<String, String> = mapOf(
        "status" to "UP",
        "application" to "SmartMart Backend",
        "message" to "Backend is running successfully"
    )
}
