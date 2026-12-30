package com.example.adoublee.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adoublee.R
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.ui.theme.TabularNumberStyle

private val BULLET_LINE_REGEX = Regex("^\\s*[*-]\\s+")
private val HEADING_LINE_REGEX = Regex("^#{1,6}\\s+")
private val INLINE_TOKEN_REGEX = Regex("\\*\\*(.+?)\\*\\*|\\*(.+?)\\*")

/**
 * Mengubah format Markdown sederhana dari ringkasan AI (**bold**, *italic*,
 * heading `#`, dan bullet `* ` / `- `) menjadi [AnnotatedString] rapi tanpa
 * library eksternal.
 */
fun parseFormattedSummary(raw: String): AnnotatedString {
    val lines = raw.trim().replace("\r\n", "\n").split("\n")
    return buildAnnotatedString {
        lines.forEachIndexed { index, originalLine ->
            val trimmed = originalLine.trimEnd()
            when {
                HEADING_LINE_REGEX.containsMatchIn(trimmed) -> {
                    val content = trimmed.replace(HEADING_LINE_REGEX, "")
                    val start = length
                    appendInlineMarkdown(content)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                }
                BULLET_LINE_REGEX.containsMatchIn(trimmed) -> {
                    append("• ")
                    appendInlineMarkdown(trimmed.replace(BULLET_LINE_REGEX, ""))
                }
                else -> {
                    appendInlineMarkdown(trimmed)
                }
            }
            if (index < lines.lastIndex) {
                append("\n")
            }
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(line: String) {
    var cursor = 0
    for (match in INLINE_TOKEN_REGEX.findAll(line)) {
        if (match.range.first > cursor) {
            append(line.substring(cursor, match.range.first))
        }
        val boldContent = match.groups[1]?.value
        val italicContent = match.groups[2]?.value
        val start = length
        when {
            boldContent != null -> {
                append(boldContent)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            italicContent != null -> {
                append(italicContent)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < line.length) {
        append(line.substring(cursor))
    }
}

@Composable
fun FormattedSummaryText(
    text: String,
    modifier: Modifier = Modifier
) {
    val formatted = remember(text) { parseFormattedSummary(text) }
    Text(
        text = formatted,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

@Composable
fun DuplicateGroupCard(
    group: ReportGroupDto,
    modifier: Modifier = Modifier
) {
    val parts = remember(group.keyValue) {
        group.keyValue.split(" | ").map { it.trim() }.filter { it.isNotEmpty() }
    }
    val primaryValue = parts.firstOrNull().orEmpty().ifEmpty { group.keyValue }
    val secondaryDetails = remember(parts) {
        if (parts.size > 1) parts.drop(1).joinToString(" · ") else ""
    }
    val isLongText = primaryValue.length > 90 || secondaryDetails.length > 140
    var expanded by remember(group.keyValue) { mutableStateOf(false) }

    AdoubleeCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (group.isAiSimilar) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = stringResource(R.string.report_group_match_ai),
                        tone = StatusTone.WARNING
                    )
                    StatusBadge(
                        label = stringResource(R.string.report_group_count_badge, group.rowCount),
                        tone = StatusTone.NEUTRAL
                    )
                }
            } else {
                StatusBadge(
                    label = stringResource(R.string.report_group_count_badge, group.rowCount),
                    tone = StatusTone.WARNING
                )
            }
        }

        if (secondaryDetails.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = secondaryDetails,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!group.reason.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.report_group_reason_label, group.reason),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (isLongText) {
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(
                        if (expanded) R.string.report_group_collapse else R.string.report_group_expand
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(
                    R.string.report_group_rows_label,
                    group.rowNumbers.joinToString(", ")
                ),
                style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
