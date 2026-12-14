package com.example.reviews.domain.aitake

import javax.inject.Inject

data class ParsedTake(val summary: String, val loved: String?, val disliked: String?)

/**
 * Parses the model's labelled reply. Works on partial text too, so it can run on every streamed chunk.
 * If the model ignored the format, the whole reply becomes the summary.
 */
class AiTakeParser @Inject constructor() {

    fun parse(raw: String): ParsedTake {
        val text = raw.replace("**", "")
        val summaryAt = text.indexOf(SUMMARY_LABEL, ignoreCase = true)
        val lovedAt = text.indexOf(LOVED_LABEL, ignoreCase = true)
        val dislikedAt = text.indexOf(DISLIKED_LABEL, ignoreCase = true)

        if (summaryAt < 0 && lovedAt < 0 && dislikedAt < 0) {
            return ParsedTake(summary = text.trim(), loved = null, disliked = null)
        }
        val starts = listOf(summaryAt, lovedAt, dislikedAt).filter { it >= 0 }

        fun section(at: Int, label: String): String? {
            if (at < 0) return null
            val end = starts.filter { it > at }.minOrNull() ?: text.length
            return text.substring(at + label.length, end).trim().takeUnless { it.isEmpty() || it.isNoneMentioned() }
        }

        return ParsedTake(
            summary = section(summaryAt, SUMMARY_LABEL).orEmpty(),
            loved = section(lovedAt, LOVED_LABEL),
            disliked = section(dislikedAt, DISLIKED_LABEL),
        )
    }

    private fun String.isNoneMentioned() = trimEnd('.').equals("none mentioned", ignoreCase = true)
}
