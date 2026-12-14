package com.example.reviews.presentation

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.entertainment.core.ai.domain.AiBackend
import com.example.reviews.domain.aitake.AiTake

/**
 * Card at the top of the reviews list: summary of what viewers said, streamed in as the model writes.
 */
@Composable
fun AiTakeCard(
    state: AiTakeUiState,
    onGenerateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == AiTakeUiState.Hidden) return

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Header(backend = state.backendOrNull())

            when (state) {
                AiTakeUiState.Hidden -> Unit

                AiTakeUiState.NotEnoughReviews -> Text(
                    text = "Not enough reviews yet for an AI Take.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                is AiTakeUiState.Idle -> {
                    Text(
                        text = "Summarize what ${state.reviewCount} viewers said. Spoilers left out.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onGenerateClick, modifier = Modifier.fillMaxWidth()) {
                        Text(text = "Summarize reviews")
                    }
                }

                is AiTakeUiState.Streaming ->
                    if (state.take == null || state.take.summary.isBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(text = "Reading reviews…", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        TakeBody(take = state.take)
                    }

                is AiTakeUiState.Done -> {
                    TakeBody(take = state.take)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Based on ${state.take.usedReviews} of ${state.take.totalReviews} reviews · AI can be wrong",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onGenerateClick) { Text(text = "Regenerate") }
                    }
                }

                is AiTakeUiState.Error -> {
                    Text(text = state.message, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = onGenerateClick) { Text(text = "Try again") }
                }
            }
        }
    }
}

@Composable
private fun Header(backend: AiBackend?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "AI Take", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        backend?.let {
            AssistChip(
                onClick = {},
                enabled = false,
                label = { Text(text = if (it == AiBackend.CLOUD) "Cloud" else "On-device") },
            )
        }
    }
}

@Composable
private fun TakeBody(take: AiTake) {
    Text(text = take.summary, style = MaterialTheme.typography.bodyLarge)
    take.loved?.let { LabelledLine(label = "Viewers loved", text = it) }
    take.disliked?.let { LabelledLine(label = "Viewers disliked", text = it) }
}

@Composable
private fun LabelledLine(label: String, text: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$label: ") }
            append(text)
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun AiTakeUiState.backendOrNull(): AiBackend? = when (this) {
    is AiTakeUiState.Streaming -> take?.backend
    is AiTakeUiState.Done -> take.backend
    else -> null
}

private val previewTake = AiTake(
    summary = "A tense, patient thriller most viewers found gripping. The lead performance gets the most praise.",
    loved = "slow-burn tension, lead performance, score",
    disliked = "rushed final act",
    usedReviews = 6,
    totalReviews = 8,
    backend = AiBackend.CLOUD,
)

@Preview(showBackground = true)
@Composable
private fun AiTakeIdlePreview() {
    AiTakeCard(state = AiTakeUiState.Idle(reviewCount = 8), onGenerateClick = {})
}

@Preview(showBackground = true)
@Composable
private fun AiTakeDonePreview() {
    AiTakeCard(state = AiTakeUiState.Done(previewTake), onGenerateClick = {})
}

@Preview(showBackground = true)
@Composable
private fun AiTakeErrorPreview() {
    AiTakeCard(state = AiTakeUiState.Error("Couldn't create a summary right now."), onGenerateClick = {})
}
