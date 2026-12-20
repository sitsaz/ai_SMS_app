package com.example.notifications

import com.example.data.local.NotificationItem

enum class NotificationCategory {
    FINANCE,
    SOCIAL,
    MESSAGING,
    SHOPPING,
    SYSTEM,
    OTHER
}

object NotificationCategoryClassifier {

    private val financeTokens = listOf(
        "bank", "mellat", "melli", "tejarat", "saderat", "pasargad", "parsian", "saman",
        "blu", "blubank", "wepod", "keshavarzi", "sepah", "refah", "resalat", "shahr",
        "ayandeh", "maskan", "melal", "karafarin", "zarinpal", "asanpardakht", "ap.ir",
        "724", "wallet", "crypto", "nobitex", "wallex", "ramzinex", "tether",
        "banking", "finance", "paypal", "stripe", "visa", "mastercard", "payment",
        "بانک", "واریز", "برداشت", "تراکنش", "کارت", "موجودی", "پرداخت", "ریال", "تومان", "حساب"
    )

    private val messagingTokens = listOf(
        "telegram", "org.telegram", "whatsapp", "eitaa", "bale", "rubika", "soroush",
        "igap", "gap", "signal", "viber", "discord", "slack", "teams", "messenger",
        "gmail", "mail", "email", "outlook", "yahoo", "chat",
        "تلگرام", "واتساپ", "ایتا", "بله", "روبیکا", "سروش", "پیام جدید"
    )

    private val socialTokens = listOf(
        "instagram", "twitter", "x.com", "facebook", "linkedin", "tiktok", "youtube",
        "reddit", "snapchat", "pinterest", "threads", "clubhouse", "aparat", "virgool",
        "اینستاگرام", "توییتر", "یوتیوب", "آپارات", "لایک", "کامنت", "فالوور"
    )

    private val shoppingTokens = listOf(
        "digikala", "torob", "divar", "sheypoor", "basalam", "snapp", "tapsi", "okala",
        "technolife", "amazon", "ebay", "aliexpress", "shop", "store", "market",
        "دیجی‌کالا", "دیجیکالا", "ترب", "دیوار", "شیپور", "اسنپ", "تپسی", "سفارش", "خرید", "مرسوله"
    )

    private val systemTokens = listOf(
        "android", "systemui", "gms", "google.android", "miui", "samsung", "huawei",
        "settings", "download", "update", "battery", "security", "play store", "vending",
        "phone", "dialer", "telecom", "calendar", "clock", "alarm", "wifi", "bluetooth",
        "سیستم", "به‌روزرسانی", "آپدیت", "باتری", "دانلود", "هشدار سیستم"
    )

    fun classify(item: NotificationItem): NotificationCategory {
        return classify(
            packageName = item.packageName,
            appName = item.appName,
            title = item.senderOrTitle,
            body = item.body
        )
    }

    fun classify(
        packageName: String,
        appName: String,
        title: String,
        body: String
    ): NotificationCategory {
        val pkgAndApp = "$packageName $appName".lowercase()
        val combined = "$pkgAndApp $title $body".lowercase()

        return when {
            financeTokens.any { pkgAndApp.contains(it) } ||
                listOf("واریز", "برداشت", "تراکنش", "موجودی", "balance", "payment", "transaction", "deposit", "debit").any { combined.contains(it) } ->
                NotificationCategory.FINANCE

            messagingTokens.any { pkgAndApp.contains(it) } ->
                NotificationCategory.MESSAGING

            socialTokens.any { pkgAndApp.contains(it) } ->
                NotificationCategory.SOCIAL

            shoppingTokens.any { pkgAndApp.contains(it) } ||
                listOf("سفارش شما", "کد پیگیری مرسوله", "shipped", "delivery", "order #").any { combined.contains(it) } ->
                NotificationCategory.SHOPPING

            systemTokens.any { pkgAndApp.contains(it) } ->
                NotificationCategory.SYSTEM

            else -> NotificationCategory.OTHER
        }
    }
}
