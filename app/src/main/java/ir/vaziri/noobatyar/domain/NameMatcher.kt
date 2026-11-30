package ir.vaziri.noobatyar.domain

import ir.vaziri.noobatyar.ui.toEnglishDigits

object NameMatcher {

    fun normalizePersian(text: String): String = text
        .toEnglishDigits()
        .replace('ي', 'ی')
        .replace('ى', 'ی')
        .replace('ك', 'ک')
        .replace('آ', 'ا')
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('ؤ', 'و')
        .replace('ئ', 'ی')
        .replace("ـ", "")
        .replace('\u200C', ' ')
        .replace(Regex("[\\u064B-\\u065F]"), "")
        .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF\\s:/.-]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()

    fun calculateScore(cellText: String, targetUserName: String): Int {
        val normCell = normalizePersian(cellText)
        val normUser = normalizePersian(targetUserName)
        if (normCell.isBlank() || normUser.isBlank()) return 0

        if (normCell == normUser) return 100
        if (normCell.contains(normUser)) return 95
        if (normUser.contains(normCell) && normCell.length >= 5) return 90

        val userTokens = normUser.split(' ').filter { it.length >= 2 }
        val cellTokens = normCell.split(' ').filter { it.length >= 2 }

        if (userTokens.isEmpty() || cellTokens.isEmpty()) return 0

        if (userTokens.size >= 2) {
            val matchesAll = userTokens.all { uTok -> cellTokens.any { cTok -> cTok == uTok || cTok.contains(uTok) || uTok.contains(cTok) } }
            if (matchesAll) return 85

            val lastNameToken = userTokens.last()
            val matchesLastName = cellTokens.any { cTok -> cTok == lastNameToken || cTok.contains(lastNameToken) }
            val firstNameToken = userTokens.first()
            val matchesFirstName = cellTokens.any { cTok -> cTok == firstNameToken || cTok.contains(firstNameToken) }

            if (matchesLastName && matchesFirstName) return 80
            return 0
        }

        val singleTok = userTokens.first()
        val matchSingle = cellTokens.any { cTok -> cTok == singleTok }
        if (matchSingle) return 70

        return 0
    }

    fun isPlausiblePersonName(value: String): Boolean {
        val n = normalizePersian(value)
        if (n.length < 4) return false
        if (n.contains("تاریخ") || n.contains("روز") || n.contains("ردیف") || n.contains("هفته") || n.contains("صفحه")) return false
        if (n.contains("شیفت") || n.contains("مرخص") || n.contains("تعط") || n.contains("off")) return false
        if (Regex("\\d{1,2}:\\d{2}").containsMatchIn(n)) return false
        return n.any { it in 'ا'..'ی' } && n.split(' ').count { it.length > 1 } >= 2
    }
}
