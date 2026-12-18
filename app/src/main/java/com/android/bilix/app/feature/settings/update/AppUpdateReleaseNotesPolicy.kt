package com.android.bilix.app.feature.settings

private const val EMPTY_RELEASE_NOTES_PLACEHOLDER = "暂无更新说明"
private val RELEASE_NOTES_HEADING_REGEX = Regex("^#{1,2}\\s+.+")
private val RELEASE_NOTES_UNORDERED_BULLET_REGEX = Regex("^[-*+]\\s+.+")
private val RELEASE_NOTES_ORDERED_BULLET_REGEX = Regex("^\\d+[.)]\\s+.+")
private val RELEASE_NOTES_ORDERED_PREFIX_REGEX = Regex("^\\d+[.)]\\s+")

internal sealed interface AppUpdateReleaseNotesBlock {
    data class Heading(val text: String, val level: Int) : AppUpdateReleaseNotesBlock
    data class Bullet(val text: String, val ordered: Boolean) : AppUpdateReleaseNotesBlock
    data object Divider : AppUpdateReleaseNotesBlock
    data class Paragraph(val text: String) : AppUpdateReleaseNotesBlock
}

internal fun resolveUpdateReleaseNotesText(releaseNotes: String): String {
    return releaseNotes.trim().ifBlank { EMPTY_RELEASE_NOTES_PLACEHOLDER }
}

internal fun parseUpdateReleaseNotes(releaseNotes: String): List<AppUpdateReleaseNotesBlock> {
    val normalized = resolveUpdateReleaseNotesText(releaseNotes)
    return normalized.lineSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
        .map { line ->
            when {
                line.matches(RELEASE_NOTES_HEADING_REGEX) -> {
                    val level = line.takeWhile { it == '#' }.length
                    AppUpdateReleaseNotesBlock.Heading(line.drop(level).trim(), level)
                }
                line == "---" || line == "***" || line == "___" -> AppUpdateReleaseNotesBlock.Divider
                line.matches(RELEASE_NOTES_UNORDERED_BULLET_REGEX) -> AppUpdateReleaseNotesBlock.Bullet(
                    text = line.drop(1).trim(),
                    ordered = false
                )
                line.matches(RELEASE_NOTES_ORDERED_BULLET_REGEX) -> AppUpdateReleaseNotesBlock.Bullet(
                    text = line.replaceFirst(RELEASE_NOTES_ORDERED_PREFIX_REGEX, ""),
                    ordered = true
                )
                else -> AppUpdateReleaseNotesBlock.Paragraph(line)
            }
        }
        .toList()
}
