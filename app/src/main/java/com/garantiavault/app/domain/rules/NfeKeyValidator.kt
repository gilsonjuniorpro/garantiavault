package com.garantiavault.app.domain.rules

data class NfeKeyInfo(
    val normalizedDigits: String,
    val formattedKey: String,
    val ufCode: String,
    val ufAcronym: String?,
    val emissionMonthYear: String,
    val formattedCnpj: String,
    val isValidLength: Boolean,
    val isValidStructure: Boolean
)

/**
 * Parses and validates 44-digit Brazilian NF-e access keys (Chave de Acesso).
 */
object NfeKeyValidator {

    private val ufByCode = mapOf(
        "11" to "RO", "12" to "AC", "13" to "AM", "14" to "RR", "15" to "PA",
        "16" to "AP", "17" to "TO", "21" to "MA", "22" to "PI", "23" to "CE",
        "24" to "RN", "25" to "PB", "26" to "PE", "27" to "AL", "28" to "SE",
        "29" to "BA", "31" to "MG", "32" to "ES", "33" to "RJ", "35" to "SP",
        "41" to "PR", "42" to "SC", "43" to "RS", "50" to "MS", "51" to "MT",
        "52" to "GO", "53" to "DF"
    )

    fun parse(rawInput: String): NfeKeyInfo? {
        val digits = rawInput.filter { it.isDigit() }
        if (digits.isEmpty()) return null

        val formatted = digits.chunked(4).joinToString(" ")
        if (digits.length != 44) {
            return NfeKeyInfo(
                normalizedDigits = digits,
                formattedKey = formatted,
                ufCode = digits.take(2),
                ufAcronym = ufByCode[digits.take(2)],
                emissionMonthYear = "",
                formattedCnpj = "",
                isValidLength = false,
                isValidStructure = false
            )
        }

        val ufCode = digits.substring(0, 2)
        val uf = ufByCode[ufCode]
        val yy = digits.substring(2, 4)
        val mm = digits.substring(4, 6)
        val monthInt = mm.toIntOrNull()
        val cnpj = digits.substring(6, 20)
        val model = digits.substring(20, 22)

        val formattedCnpj = "${cnpj.substring(0, 2)}.${cnpj.substring(2, 5)}." +
            "${cnpj.substring(5, 8)}/${cnpj.substring(8, 12)}-${cnpj.substring(12, 14)}"

        val structureOk = uf != null &&
            monthInt != null &&
            monthInt in 1..12 &&
            (model == "55" || model == "65")

        return NfeKeyInfo(
            normalizedDigits = digits,
            formattedKey = formatted,
            ufCode = ufCode,
            ufAcronym = uf,
            emissionMonthYear = "$mm/20$yy",
            formattedCnpj = formattedCnpj,
            isValidLength = true,
            isValidStructure = structureOk
        )
    }

    /**
     * Computes the official SEFAZ modulo-11 check digit for the first 43 digits of an NF-e key.
     */
    fun computeCheckDigit(first43Digits: String): Int {
        require(first43Digits.length == 43 && first43Digits.all { it.isDigit() }) {
            "Expected exactly 43 numeric digits."
        }
        var sum = 0
        var weight = 2
        for (i in 42 downTo 0) {
            sum += first43Digits[i].digitToInt() * weight
            weight = if (weight == 9) 2 else weight + 1
        }
        val remainder = sum % 11
        return if (remainder < 2) 0 else 11 - remainder
    }
}
