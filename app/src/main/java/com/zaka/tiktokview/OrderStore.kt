package com.zaka.tiktokview

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Lưu lịch sử đơn hàng cục bộ trong SQLite để theo dõi tiến độ.
 */
class OrderStore(context: Context) : SQLiteOpenHelper(context, "nonbuff_orders.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS orders (
                order_id INTEGER PRIMARY KEY,
                service_id INTEGER NOT NULL,
                service_name TEXT NOT NULL,
                link TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                charge TEXT NOT NULL,
                currency TEXT NOT NULL,
                start_count TEXT NOT NULL,
                remains TEXT NOT NULL,
                status TEXT NOT NULL,
                refillable INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun saveOrder(order: LocalOrder) {
        runCatching {
            val cv = ContentValues().apply {
                put("order_id", order.orderId)
                put("service_id", order.serviceId)
                put("service_name", order.serviceName)
                put("link", order.link)
                put("quantity", order.quantity)
                put("charge", order.charge)
                put("currency", order.currency)
                put("start_count", order.startCount)
                put("remains", order.remains)
                put("status", order.status)
                put("refillable", if (order.refillable) 1 else 0)
                put("created_at", order.createdAt)
            }
            writableDatabase.insertWithOnConflict("orders", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun updateStatus(info: OrderStatusInfo) {
        runCatching {
            val cv = ContentValues().apply {
                put("charge", info.charge)
                put("start_count", info.startCount)
                put("status", info.status)
                put("remains", info.remains)
            }
            writableDatabase.update("orders", cv, "order_id = ?", arrayOf(info.orderId.toString()))
        }
    }

    fun listOrders(limit: Int = 100): List<LocalOrder> {
        val out = ArrayList<LocalOrder>()
        runCatching {
            readableDatabase.rawQuery(
                "SELECT order_id, service_id, service_name, link, quantity, charge, currency, start_count, remains, status, refillable, created_at " +
                    "FROM orders ORDER BY created_at DESC LIMIT ?",
                arrayOf(limit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    out.add(
                        LocalOrder(
                            orderId = c.getLong(0),
                            serviceId = c.getInt(1),
                            serviceName = c.getString(2),
                            link = c.getString(3),
                            quantity = c.getInt(4),
                            charge = c.getString(5),
                            currency = c.getString(6),
                            startCount = c.getString(7),
                            remains = c.getString(8),
                            status = c.getString(9),
                            refillable = c.getInt(10) != 0,
                            createdAt = c.getLong(11),
                        )
                    )
                }
            }
        }
        return out
    }

    fun clearAll() {
        runCatching { writableDatabase.delete("orders", null, null) }
    }
}
