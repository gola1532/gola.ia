package com.example.core

import java.math.BigInteger
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

data class StatsReport(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val variance: Double,
    val stdDev: Double,
    val min: Double,
    val max: Double,
    val range: Double
)

data class CsvSummary(
    val rowCount: Int,
    val columns: List<String>,
    val numericSummaries: Map<String, StatsReport>,
    val rawPreview: String
)

object MathAndCsvEngine {

    fun parseNumbers(input: String): List<Double> {
        return input
            .split(Regex("[,;\\s\\n]+"))
            .map { it.trim().replace(',', '.') }
            .mapNotNull { it.toDoubleOrNull() }
    }

    fun computeStats(values: List<Double>): StatsReport? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val median = if (n % 2 == 1) sorted[n / 2]
        else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        val variance = sorted.sumOf { (it - mean).pow(2) } / n
        val stdDev = sqrt(variance)
        return StatsReport(
            count = n,
            sum = sum,
            mean = mean,
            median = median,
            variance = variance,
            stdDev = stdDev,
            min = sorted.first(),
            max = sorted.last(),
            range = sorted.last() - sorted.first()
        )
    }

    fun combinations(n: Int, k: Int): BigInteger? {
        if (n < 0 || k < 0 || k > n || n > 1000) return null
        val effK = minOf(k, n - k)
        var result = BigInteger.ONE
        for (i in 1..effK) {
            result = result.multiply(BigInteger.valueOf((n - effK + i).toLong()))
                .divide(BigInteger.valueOf(i.toLong()))
        }
        return result
    }

    fun permutations(n: Int, k: Int): BigInteger? {
        if (n < 0 || k < 0 || k > n || n > 500) return null
        var result = BigInteger.ONE
        for (i in 0 until k) {
            result = result.multiply(BigInteger.valueOf((n - i).toLong()))
        }
        return result
    }

    fun binomialProbability(n: Int, k: Int, p: Double): Double? {
        if (n < 0 || k < 0 || k > n || p < 0.0 || p > 1.0 || n > 200) return null
        val c = combinations(n, k)?.toDouble() ?: return null
        return c * p.pow(k) * (1.0 - p).pow(n - k)
    }

    fun compoundInterest(principal: Double, monthlyRatePercent: Double, months: Int): Double {
        val rate = monthlyRatePercent / 100.0
        return principal * (1.0 + rate).pow(months)
    }

    fun parseCsv(csvContent: String): CsvSummary {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) {
            return CsvSummary(0, emptyList(), emptyMap(), "")
        }
        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        val headers = lines.first().split(delimiter).map { it.trim().removeSurrounding("\"") }
        val dataLines = lines.drop(1)
        val numericBuckets = headers.associateWith { mutableListOf<Double>() }

        dataLines.forEach { line ->
            val cols = line.split(delimiter)
            headers.forEachIndexed { idx, header ->
                val raw = cols.getOrNull(idx)?.trim()?.removeSurrounding("\"")?.replace(',', '.')
                val num = raw?.toDoubleOrNull()
                if (num != null) numericBuckets[header]?.add(num)
            }
        }

        val summaries = numericBuckets
            .filterValues { it.isNotEmpty() }
            .mapValues { (_, list) -> computeStats(list)!! }

        return CsvSummary(
            rowCount = dataLines.size,
            columns = headers,
            numericSummaries = summaries,
            rawPreview = lines.take(8).joinToString("\n")
        )
    }

    fun formatPt(value: Double, decimals: Int = 2): String =
        String.format(Locale.forLanguageTag("pt-BR"), "%.${decimals}f", value)
}
