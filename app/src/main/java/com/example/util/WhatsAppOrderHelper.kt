package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.OrderWithItems
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WhatsAppOrderHelper {

    fun formatHindiOrderMessage(orderWithItems: OrderWithItems): String {
        val order = orderWithItems.order
        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("hi", "IN"))
            .format(Date(order.createdAt))

        return buildString {
            appendLine("🛒 *नया ऑर्डर — Chahal Kiryana Store*")
            appendLine("📍 ग्राम देवरड़, जुलाना, जींद, हरियाणा")
            appendLine("━━━━━━━━━━━━━━")
            appendLine("🆔 *ऑर्डर नंबर:* ${order.orderNumber}")
            appendLine("📅 *समय:* $dateText")
            appendLine("👤 *ग्राहक:* ${order.customerName}")
            appendLine("📞 *मोबाइल:* ${order.customerPhone}")
            appendLine("🏠 *पता:* ${order.customerAddress}")
            appendLine("━━━━━━━━━━━━━━")
            appendLine("📦 *सामान की सूची:*")
            orderWithItems.items.forEachIndexed { index, item ->
                appendLine("${index + 1}. ${item.productName} (${item.unit}) — ${item.quantity} × ₹${item.unitPrice} = *₹${item.lineTotal}*")
            }
            appendLine("━━━━━━━━━━━━━━")
            appendLine("🚚 *होम डिलीवरी:* मुफ़्त (₹0)")
            appendLine("💵 *भुगतान:* ${order.paymentMode}")
            appendLine("💰 *कुल बिल:* *₹${order.totalAmount}*")
            appendLine("━━━━━━━━━━━━━━")
            append("कृपया यह ऑर्डर जल्द डिलीवर करें। धन्यवाद! 🙏")
        }
    }

    /**
     * Opens WhatsApp directly to the store owner's 10-digit Indian mobile number
     * with the pre-filled Hindi order bill. If no owner number is saved yet or
     * WhatsApp is not installed, gracefully opens the Android Share Sheet so
     * the user can pick WhatsApp or SMS without any dead-end error.
     */
    fun sendOrderToWhatsApp(
        context: Context,
        orderWithItems: OrderWithItems,
        ownerWhatsAppNumber: String,
    ) {
        val message = formatHindiOrderMessage(orderWithItems)
        val digits = ownerWhatsAppNumber.filter { it.isDigit() }.takeLast(10)

        if (digits.length == 10) {
            val encoded = Uri.encode(message)
            val waUri = Uri.parse("https://wa.me/91$digits?text=$encoded")
            val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(waIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to standard chooser below
            }
        } else {
            Toast.makeText(
                context,
                "दुकानदार पैनल में WhatsApp नंबर सेव करें — अभी शेयर मेनू खुल रहा है।",
                Toast.LENGTH_LONG,
            ).show()
        }

        // Clean fallback share intent targeting WhatsApp first or chooser
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(sendIntent)
        } catch (_: ActivityNotFoundException) {
            val chooserIntent = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                },
                "ऑर्डर भेजें",
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(chooserIntent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(
                    context,
                    "इस फ़ोन में WhatsApp या शेयर ऐप उपलब्ध नहीं है।",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }
}
