package com.zaka.tiktokview

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Client gọi chuẩn SMM API v2 (POST application/x-www-form-urlencoded → JSON).
 * Tương thích SubSieuToc (https://subsieutoc.com/api/v2) và các panel SMM v2 chuẩn.
 */
class SmmApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetchBalance(apiUrl: String, apiKey: String): BalanceInfo = withContext(Dispatchers.IO) {
        val body = postForm(
            apiUrl,
            mapOf(
                "key" to apiKey,
                "action" to "balance",
            )
        )
        parseBalance(body)
    }

    suspend fun fetchServices(apiUrl: String, apiKey: String): List<SmmService> = withContext(Dispatchers.IO) {
        val body = postForm(
            apiUrl,
            mapOf(
                "key" to apiKey,
                "action" to "services",
            )
        )
        parseServices(body)
    }

    suspend fun addOrder(
        apiUrl: String,
        apiKey: String,
        serviceId: Int,
        link: String,
        quantity: Int,
        comments: String? = null,
    ): Long = withContext(Dispatchers.IO) {
        val params = LinkedHashMap<String, String>()
        params["key"] = apiKey
        params["action"] = "add"
        params["service"] = serviceId.toString()
        params["link"] = link
        if (!comments.isNullOrBlank()) {
            params["comments"] = comments
        } else {
            params["quantity"] = quantity.toString()
        }
        val body = postForm(apiUrl, params)
        parseAddOrder(body)
    }

    suspend fun fetchOrderStatus(apiUrl: String, apiKey: String, orderId: Long): OrderStatusInfo =
        withContext(Dispatchers.IO) {
            val body = postForm(
                apiUrl,
                mapOf(
                    "key" to apiKey,
                    "action" to "status",
                    "order" to orderId.toString(),
                )
            )
            parseOrderStatus(orderId, body)
        }

    suspend fun createRefill(apiUrl: String, apiKey: String, orderId: Long): String =
        withContext(Dispatchers.IO) {
            val body = postForm(
                apiUrl,
                mapOf(
                    "key" to apiKey,
                    "action" to "refill",
                    "order" to orderId.toString(),
                )
            )
            parseRefill(body)
        }

    private fun postForm(apiUrl: String, params: Map<String, String>): String {
        val form = FormBody.Builder()
        for ((k, v) in params) {
            form.add(k, v)
        }
        val req = Request.Builder()
            .url(apiUrl.trim())
            .post(form.build())
            .header("Accept", "application/json")
            .header("User-Agent", "Nonbuff-Android/2.0")
            .build()

        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty().trim()
            if (!resp.isSuccessful && text.isEmpty()) {
                throw IOException("Lỗi HTTP ${resp.code}")
            }
            if (text.isEmpty()) {
                throw IOException("Máy chủ trả về dữ liệu trống (HTTP ${resp.code})")
            }
            return text
        }
    }

    companion object {
        private val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

        fun extractLinks(raw: String, autoExtract: Boolean): List<String> {
            val out = LinkedHashSet<String>()
            for (line in raw.lines()) {
                val t = line.trim()
                if (t.isEmpty()) continue
                if (autoExtract) {
                    val found = urlRegex.findAll(t)
                        .map { it.value.trimEnd(',', '.', ')', ']', ';') }
                        .toList()
                    if (found.isNotEmpty()) {
                        out.addAll(found)
                        continue
                    }
                }
                out.add(t)
            }
            return out.toList()
        }

        fun checkJsonError(obj: JSONObject) {
            val err = obj.optString("error", "").trim()
            if (err.isNotEmpty()) {
                throw IOException(err)
            }
        }

        fun parseBalance(raw: String): BalanceInfo {
            val obj = runCatching { JSONObject(raw) }.getOrElse {
                throw IOException("Phản hồi số dư không đúng định dạng JSON")
            }
            checkJsonError(obj)
            val balRaw = obj.optString("balance", "0").trim()
            val bal = balRaw.replace(",", "").toDoubleOrNull() ?: 0.0
            val currency = obj.optString("currency", "VND").trim().ifEmpty { "VND" }
            return BalanceInfo(bal, balRaw, currency)
        }

        fun parseServices(raw: String): List<SmmService> {
            val trimmed = raw.trim()
            if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                checkJsonError(obj)
                throw IOException("Máy chủ không trả về danh sách dịch vụ")
            }
            val arr = runCatching { JSONArray(trimmed) }.getOrElse {
                throw IOException("Không đọc được danh sách dịch vụ từ máy chủ")
            }
            val out = ArrayList<SmmService>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optInt("service", o.optString("service").toIntOrNull() ?: 0)
                if (id <= 0) continue
                val name = o.optString("name", "Dịch vụ #$id").trim()
                val type = o.optString("type", "Default").trim()
                val category = o.optString("category", "Khác").trim().ifEmpty { "Khác" }
                val rateRaw = o.optString("rate", "0").trim()
                val rate = rateRaw.replace(",", "").toDoubleOrNull() ?: 0.0
                val min = o.optString("min", "1").replace(",", "").toIntOrNull() ?: 1
                val max = o.optString("max", "100000").replace(",", "").toIntOrNull() ?: 100_000
                val refillVal = o.opt("refill")
                val refill = when (refillVal) {
                    is Boolean -> refillVal
                    is Number -> refillVal.toInt() != 0
                    is String -> refillVal.equals("true", true) || refillVal == "1"
                    else -> false
                }
                out.add(SmmService(id, name, type, category, rate, rateRaw, min, max, refill))
            }
            return out
        }

        fun parseAddOrder(raw: String): Long {
            val obj = runCatching { JSONObject(raw) }.getOrElse {
                throw IOException("Phản hồi đặt đơn không hợp lệ")
            }
            checkJsonError(obj)
            val orderId = obj.optLong("order", obj.optString("order").toLongOrNull() ?: -1L)
            if (orderId <= 0L) {
                throw IOException("Không nhận được mã đơn hàng từ máy chủ")
            }
            return orderId
        }

        fun parseOrderStatus(orderId: Long, raw: String): OrderStatusInfo {
            val obj = runCatching { JSONObject(raw) }.getOrElse {
                throw IOException("Phản hồi trạng thái đơn không hợp lệ")
            }
            checkJsonError(obj)
            return OrderStatusInfo(
                orderId = orderId,
                charge = obj.optString("charge", "-"),
                startCount = obj.optString("start_count", "-"),
                status = obj.optString("status", "Unknown"),
                remains = obj.optString("remains", "-"),
            )
        }

        fun parseRefill(raw: String): String {
            val obj = runCatching { JSONObject(raw) }.getOrElse {
                throw IOException("Phản hồi bảo hành không hợp lệ")
            }
            checkJsonError(obj)
            val refillId = obj.optString("refill", "").trim()
            return if (refillId.isNotEmpty()) "Đã gửi yêu cầu bảo hành (#$refillId)" else "Đã gửi yêu cầu bảo hành"
        }
    }
}
