package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class ComplaintStatus(val storageKey: String, val labelBn: String, val stepIndex: Int) {
    REVIEW("পর্যালোচনাধীন", "পর্যালোচনাধীন", 0),
    ACTION("ব্যবস্থা নেওয়া হচ্ছে", "ব্যবস্থা নেওয়া হচ্ছে", 1),
    DONE("সমাধান হয়েছে", "সমাধান হয়েছে", 2);

    companion object {
        fun fromKey(key: String): ComplaintStatus =
            entries.firstOrNull { it.storageKey == key || it.name == key } ?: REVIEW
    }
}

enum class PrivacyMode(val storageKey: String, val labelBn: String) {
    NAMED("named", "নাম ও ফোন নম্বরসহ"),
    ANONYMOUS("anonymous", "পরিচয় গোপন রেখে");

    companion object {
        fun fromKey(key: String): PrivacyMode =
            entries.firstOrNull { it.storageKey == key } ?: NAMED
    }
}

enum class ComplaintCategory(val labelBn: String, val shortHintBn: String) {
    ROADS("রাস্তা ও যোগাযোগ", "ভাঙা রাস্তা, কালভার্ট, ব্রিজ"),
    WATER("পানি ও ড্রেনেজ", "জলাবদ্ধতা, ড্রেন, নলকূপ"),
    EDUCATION("শিক্ষা", "বিদ্যালয়, অবকাঠামো, শিক্ষক"),
    HEALTH("স্বাস্থ্যসেবা", "ক্লিনিক, ওষুধ, টিকা"),
    CLEANLINESS("পরিচ্ছন্নতা", "বর্জ্য, হাট-বাজার, খাল"),
    ELECTRICITY("বিদ্যুৎ ও সড়কবাতি", "বাতি, খুঁটি, সংযোগ"),
    CIVIC_SERVICE("নাগরিক সেবা", "সনদ, জন্ম নিবন্ধন, ভাতা"),
    OTHER("অন্যান্য", "পরামর্শ বা সাধারণ সমস্যা");

    companion object {
        fun fromLabel(label: String): ComplaintCategory =
            entries.firstOrNull { it.labelBn == label } ?: OTHER
    }
}

object CivicConstants {
    val WARDS_BN: List<String> = listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯")
    const val MAX_VILLAGE_LENGTH = 80
    const val MAX_DETAILS_LENGTH = 1200
    const val MAX_NAME_LENGTH = 80
    const val MAX_PHONE_LENGTH = 20
}

object BanglaUtils {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(value: Any): String {
        val raw = value.toString()
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDateBn(timestampMillis: Long): String {
        val formatted = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(timestampMillis))
        return toBanglaDigits(formatted)
    }

    fun generateTrackingId(): String {
        val number = Random.nextInt(100000, 999999)
        return "AU-$number"
    }

    fun normalizeTrackingId(input: String): String =
        input.trim().uppercase(Locale.ENGLISH)
}
