package com.zaka.tiktokview

data class BalanceInfo(
    val balance: Double,
    val balanceRaw: String,
    val currency: String,
)

data class SmmService(
    val id: Int,
    val name: String,
    val type: String,
    val category: String,
    val rate: Double,
    val rateRaw: String,
    val min: Int,
    val max: Int,
    val refill: Boolean,
) {
    fun requiresComments(): Boolean = type.contains("comment", ignoreCase = true)
}

data class OrderStatusInfo(
    val orderId: Long,
    val charge: String,
    val startCount: String,
    val status: String,
    val remains: String,
)

data class LocalOrder(
    val orderId: Long,
    val serviceId: Int,
    val serviceName: String,
    val link: String,
    val quantity: Int,
    val charge: String,
    val currency: String,
    val startCount: String,
    val remains: String,
    val status: String,
    val refillable: Boolean,
    val createdAt: Long,
)
