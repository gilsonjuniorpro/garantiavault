package com.garantiavault.app.domain.rules

import kotlin.math.abs

/**
 * Formatação e parsing de valores monetários em BRL (R$) utilizando inteiros em centavos (`Long`)
 * para eliminar qualquer imprecisão de ponto flutuante.
 */
object CurrencyFormatter {

    fun formatBrl(cents: Long): String {
        val isNegative = cents < 0L
        val absoluteCents = abs(cents)
        val reais = absoluteCents / 100L
        val centavos = absoluteCents % 100L

        val reaisGrouped = reais.toString()
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()

        val centavosFormatted = centavos.toString().padStart(2, '0')
        val prefix = if (isNegative) "-R$ " else "R$ "
        return "$prefix$reaisGrouped,$centavosFormatted"
    }

    /**
     * Formata centavos para exibição em campos editáveis sem o prefixo "R$" (ex.: "8.499,00").
     */
    fun formatInputFromCents(cents: Long): String {
        if (cents <= 0L) return ""
        val reais = cents / 100L
        val centavos = cents % 100L
        val reaisGrouped = reais.toString()
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()
        return "$reaisGrouped,${centavos.toString().padStart(2, '0')}"
    }

    /**
     * Converte entrada de usuário em formato brasileiro ("8.499,00", "R$ 649,90", "1200")
     * para centavos exatos em `Long`. Retorna `null` se a entrada for inválida.
     */
    fun parseBrlToCents(rawInput: String): Long? {
        val cleaned = rawInput
            .replace("R$", "", ignoreCase = true)
            .replace("\\s".toRegex(), "")
            .trim()

        if (cleaned.isEmpty()) return null

        val isNegative = cleaned.startsWith("-")
        val unsigned = cleaned.removePrefix("-").removePrefix("+")
        if (unsigned.isEmpty()) return null

        val normalized = when {
            unsigned.contains(",") -> {
                val parts = unsigned.split(",")
                if (parts.size != 2) return null
                val integerPart = parts[0].replace(".", "")
                val decimalPart = parts[1]
                if (!integerPart.all { it.isDigit() } || !decimalPart.all { it.isDigit() }) return null
                if (decimalPart.length > 2) return null
                val reais = integerPart.ifEmpty { "0" }.toLongOrNull() ?: return null
                val centavos = decimalPart.padEnd(2, '0').toLongOrNull() ?: return null
                reais * 100L + centavos
            }
            unsigned.contains(".") -> {
                val dotParts = unsigned.split(".")
                val looksLikeDecimal = dotParts.size == 2 && dotParts[1].length in 1..2
                if (looksLikeDecimal) {
                    val integerPart = dotParts[0]
                    val decimalPart = dotParts[1]
                    if (!integerPart.all { it.isDigit() } || !decimalPart.all { it.isDigit() }) return null
                    val reais = integerPart.ifEmpty { "0" }.toLongOrNull() ?: return null
                    val centavos = decimalPart.padEnd(2, '0').toLongOrNull() ?: return null
                    reais * 100L + centavos
                } else {
                    val integerPart = unsigned.replace(".", "")
                    if (!integerPart.all { it.isDigit() }) return null
                    val reais = integerPart.toLongOrNull() ?: return null
                    reais * 100L
                }
            }
            else -> {
                if (!unsigned.all { it.isDigit() }) return null
                val reais = unsigned.toLongOrNull() ?: return null
                reais * 100L
            }
        }

        return if (isNegative) -normalized else normalized
    }

    /**
     * Interpreta apenas dígitos digitados em máscara progressiva de centavos (estilo app bancário).
     */
    fun digitsToCents(digitsOnly: String): Long {
        val filtered = digitsOnly.filter { it.isDigit() }.take(12)
        return filtered.toLongOrNull() ?: 0L
    }
}
