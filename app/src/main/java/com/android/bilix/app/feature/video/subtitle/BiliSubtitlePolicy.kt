package com.android.bilix.app.feature.video.subtitle

import com.android.bilix.app.data.model.response.SubtitleItem

typealias SubtitleCue = com.android.bilix.app.core.subtitle.SubtitleCue
typealias SubtitleWordSpan = com.android.bilix.app.core.subtitle.SubtitleWordSpan
typealias SubtitleLoadResult = com.android.bilix.app.core.subtitle.SubtitleLoadResult
typealias SubtitleTrackMeta = com.android.bilix.app.core.subtitle.SubtitleTrackMeta
typealias SubtitleTrackOption = com.android.bilix.app.core.subtitle.SubtitleTrackOption
typealias SubtitleLanguageSelection = com.android.bilix.app.core.subtitle.SubtitleLanguageSelection
typealias SubtitleDisplayMode = com.android.bilix.app.core.subtitle.SubtitleDisplayMode
typealias SubtitleDisplayOption = com.android.bilix.app.core.subtitle.SubtitleDisplayOption
typealias SubtitlePreferenceSession = com.android.bilix.app.core.subtitle.SubtitlePreferenceSession
typealias SubtitleControlAvailability = com.android.bilix.app.core.subtitle.SubtitleControlAvailability
typealias SubtitleTextSizeSpec = com.android.bilix.app.core.subtitle.SubtitleTextSizeSpec
typealias SubtitleAutoPreference = com.android.bilix.app.core.subtitle.SubtitleAutoPreference

fun normalizeBilibiliSubtitleUrl(raw: String): String = com.android.bilix.app.core.subtitle.normalizeBilibiliSubtitleUrl(raw = raw)

fun isTrustedBilibiliSubtitleUrl(raw: String): Boolean = com.android.bilix.app.core.subtitle.isTrustedBilibiliSubtitleUrl(raw = raw)

fun isLikelyAiSubtitleTrack(track: SubtitleTrackMeta): Boolean = com.android.bilix.app.core.subtitle.isLikelyAiSubtitleTrack(track = track)

fun buildSubtitleTrackKey(
    subtitleId: Long,
    subtitleIdStr: String,
    languageCode: String?,
    subtitleUrl: String
): String = com.android.bilix.app.core.subtitle.buildSubtitleTrackKey(subtitleId = subtitleId, subtitleIdStr = subtitleIdStr, languageCode = languageCode, subtitleUrl = subtitleUrl)

fun mapPlayerInfoSubtitleTracks(subtitles: List<SubtitleItem>): List<SubtitleTrackMeta> = com.android.bilix.app.core.subtitle.mapPlayerInfoSubtitleTracks(subtitles = subtitles)

fun resolveSubtitleTrackDisplayLabel(track: SubtitleTrackMeta): String = com.android.bilix.app.core.subtitle.resolveSubtitleTrackDisplayLabel(track = track)

fun buildSubtitleTrackOptions(
    tracks: List<SubtitleTrackMeta>,
    selectedTrackKey: String?
): List<SubtitleTrackOption> = com.android.bilix.app.core.subtitle.buildSubtitleTrackOptions(tracks = tracks, selectedTrackKey = selectedTrackKey)

fun normalizeSubtitleVerticalOffsetFraction(value: Float): Float = com.android.bilix.app.core.subtitle.normalizeSubtitleVerticalOffsetFraction(value = value)

fun resolveSubtitleTextSizeSpec(
    playerWidthDp: Int,
    largeTextEnabled: Boolean
): SubtitleTextSizeSpec = com.android.bilix.app.core.subtitle.resolveSubtitleTextSizeSpec(playerWidthDp = playerWidthDp, largeTextEnabled = largeTextEnabled)

fun orderSubtitleTracksByPreference(tracks: List<SubtitleTrackMeta>): List<SubtitleTrackMeta> = com.android.bilix.app.core.subtitle.orderSubtitleTracksByPreference(tracks = tracks)

fun parseBiliSubtitleBody(rawJson: String): List<SubtitleCue> = com.android.bilix.app.core.subtitle.parseBiliSubtitleBody(rawJson = rawJson)

fun resolveDefaultSubtitleLanguages(
    tracks: List<SubtitleTrackMeta>,
    preferredPrimaryLanguage: String? = null
): SubtitleLanguageSelection = com.android.bilix.app.core.subtitle.resolveDefaultSubtitleLanguages(tracks = tracks, preferredPrimaryLanguage = preferredPrimaryLanguage)

fun resolveDefaultSubtitleDisplayMode(
    hasPrimaryTrack: Boolean,
    hasSecondaryTrack: Boolean
): SubtitleDisplayMode = com.android.bilix.app.core.subtitle.resolveDefaultSubtitleDisplayMode(hasPrimaryTrack = hasPrimaryTrack, hasSecondaryTrack = hasSecondaryTrack)

fun normalizeSubtitleDisplayMode(
    preferredMode: SubtitleDisplayMode,
    hasPrimaryTrack: Boolean,
    hasSecondaryTrack: Boolean
): SubtitleDisplayMode = com.android.bilix.app.core.subtitle.normalizeSubtitleDisplayMode(preferredMode = preferredMode, hasPrimaryTrack = hasPrimaryTrack, hasSecondaryTrack = hasSecondaryTrack)

fun resolveSubtitleInitialDisplayMode(
    rememberedMode: SubtitleDisplayMode?,
    preference: SubtitleAutoPreference,
    hasPrimaryTrack: Boolean,
    hasSecondaryTrack: Boolean,
    primaryTrackLikelyAi: Boolean,
    secondaryTrackLikelyAi: Boolean,
    isMuted: Boolean,
    primaryTrackLanguage: String?,
    secondaryTrackLanguage: String?
): SubtitleDisplayMode = com.android.bilix.app.core.subtitle.resolveSubtitleInitialDisplayMode(rememberedMode = rememberedMode, preference = preference, hasPrimaryTrack = hasPrimaryTrack, hasSecondaryTrack = hasSecondaryTrack, primaryTrackLikelyAi = primaryTrackLikelyAi, secondaryTrackLikelyAi = secondaryTrackLikelyAi, isMuted = isMuted, primaryTrackLanguage = primaryTrackLanguage, secondaryTrackLanguage = secondaryTrackLanguage)

fun resolveSubtitleDisplayModePreservingManualChoice(
    currentMode: SubtitleDisplayMode,
    policyMode: SubtitleDisplayMode,
    manuallyChanged: Boolean
): SubtitleDisplayMode = com.android.bilix.app.core.subtitle.resolveSubtitleDisplayModePreservingManualChoice(currentMode = currentMode, policyMode = policyMode, manuallyChanged = manuallyChanged)

fun resolveSubtitlePreferenceSession(
    bvid: String,
    cid: Long,
    primaryLanguage: String?,
    secondaryLanguage: String?,
    primaryTrackLikelyAi: Boolean,
    secondaryTrackLikelyAi: Boolean,
    hasPrimaryTrack: Boolean,
    hasSecondaryTrack: Boolean,
    preference: SubtitleAutoPreference,
    isMuted: Boolean = false,
    rememberedMode: SubtitleDisplayMode? = null
): SubtitlePreferenceSession = com.android.bilix.app.core.subtitle.resolveSubtitlePreferenceSession(bvid = bvid, cid = cid, primaryLanguage = primaryLanguage, secondaryLanguage = secondaryLanguage, primaryTrackLikelyAi = primaryTrackLikelyAi, secondaryTrackLikelyAi = secondaryTrackLikelyAi, hasPrimaryTrack = hasPrimaryTrack, hasSecondaryTrack = hasSecondaryTrack, preference = preference, isMuted = isMuted, rememberedMode = rememberedMode)

fun resolveSubtitleDisplayModePreference(
    previousSessionKey: String?,
    nextSessionKey: String,
    previousMode: SubtitleDisplayMode,
    nextInitialMode: SubtitleDisplayMode
): SubtitleDisplayMode = com.android.bilix.app.core.subtitle.resolveSubtitleDisplayModePreference(previousSessionKey = previousSessionKey, nextSessionKey = nextSessionKey, previousMode = previousMode, nextInitialMode = nextInitialMode)

fun resolveSubtitleControlAvailability(
    primaryTrackBound: Boolean,
    secondaryTrackBound: Boolean,
    primaryCueAvailable: Boolean,
    secondaryCueAvailable: Boolean
): SubtitleControlAvailability = com.android.bilix.app.core.subtitle.resolveSubtitleControlAvailability(primaryTrackBound = primaryTrackBound, secondaryTrackBound = secondaryTrackBound, primaryCueAvailable = primaryCueAvailable, secondaryCueAvailable = secondaryCueAvailable)

fun resolveSubtitleDisplayOptions(
    primaryLabel: String,
    secondaryLabel: String,
    hasPrimaryTrack: Boolean,
    hasSecondaryTrack: Boolean
): List<SubtitleDisplayOption> = com.android.bilix.app.core.subtitle.resolveSubtitleDisplayOptions(primaryLabel = primaryLabel, secondaryLabel = secondaryLabel, hasPrimaryTrack = hasPrimaryTrack, hasSecondaryTrack = hasSecondaryTrack)

fun shouldRenderPrimarySubtitle(mode: SubtitleDisplayMode): Boolean = com.android.bilix.app.core.subtitle.shouldRenderPrimarySubtitle(mode = mode)

fun shouldRenderSecondarySubtitle(mode: SubtitleDisplayMode): Boolean = com.android.bilix.app.core.subtitle.shouldRenderSecondarySubtitle(mode = mode)

fun resolveSubtitleTextAt(cues: List<SubtitleCue>, positionMs: Long): String? = com.android.bilix.app.core.subtitle.resolveSubtitleTextAt(cues = cues, positionMs = positionMs)

fun resolveSubtitlePositionPollingIdentity(
    bvid: String?,
    cid: Long,
): String = com.android.bilix.app.core.subtitle.resolveSubtitlePositionPollingIdentity(bvid = bvid, cid = cid)

fun shouldKeepSubtitleOverlayMounted(
    overlayEnabled: Boolean,
    isInPipMode: Boolean,
    isAudioOnly: Boolean,
    suppressOverlay: Boolean,
): Boolean = com.android.bilix.app.core.subtitle.shouldKeepSubtitleOverlayMounted(overlayEnabled = overlayEnabled, isInPipMode = isInPipMode, isAudioOnly = isAudioOnly, suppressOverlay = suppressOverlay)

fun resolveSubtitleDisplayTextAt(cues: List<SubtitleCue>, positionMs: Long): String? =
    com.android.bilix.app.core.subtitle.resolveSubtitleDisplayTextAt(cues, positionMs)
