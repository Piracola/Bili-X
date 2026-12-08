package com.android.bilix.app.feature.settings.share

import kotlinx.serialization.json.JsonElement
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SETTINGS_SHARE_FILE_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)

internal fun flattenSettingsShareSections(
    sections: SettingsShareSections
): Map<String, JsonElement> {
    return buildMap {
        putAll(sections.appearance)
        putAll(sections.playback)
        putAll(sections.gesture)
        putAll(sections.danmaku)
        putAll(sections.navigation)
    }
}

internal fun filterSettingsShareSections(
    sections: SettingsShareSections,
    allowedKeys: Set<String>,
): SettingsShareSections = SettingsShareSections(
    appearance = sections.appearance.filterKeys(allowedKeys::contains),
    playback = sections.playback.filterKeys(allowedKeys::contains),
    gesture = sections.gesture.filterKeys(allowedKeys::contains),
    danmaku = sections.danmaku.filterKeys(allowedKeys::contains),
    navigation = sections.navigation.filterKeys(allowedKeys::contains),
)

fun buildSettingsShareProfile(
    profileName: String,
    appVersion: String,
    exportedAtIso: String,
    rawSettings: Map<String, JsonElement>,
    definitions: List<SettingsShareEntryDefinition>,
    deviceDebug: SettingsShareDeviceDebugInfo? = null,
): SettingsShareProfile {
    val byKey = definitions.associateBy { it.storageKey }
    val appearance = linkedMapOf<String, JsonElement>()
    val playback = linkedMapOf<String, JsonElement>()
    val gesture = linkedMapOf<String, JsonElement>()
    val danmaku = linkedMapOf<String, JsonElement>()
    val navigation = linkedMapOf<String, JsonElement>()

    rawSettings.forEach { (key, value) ->
        when (byKey[key]?.section) {
            SettingsShareSection.APPEARANCE -> appearance[key] = value
            SettingsShareSection.PLAYBACK -> playback[key] = value
            SettingsShareSection.GESTURE -> gesture[key] = value
            SettingsShareSection.DANMAKU -> danmaku[key] = value
            SettingsShareSection.NAVIGATION -> navigation[key] = value
            null -> Unit
        }
    }

    return SettingsShareProfile(
        appVersion = appVersion,
        exportedAtIso = exportedAtIso,
        profileName = profileName,
        sections = SettingsShareSections(
            appearance = appearance,
            playback = playback,
            gesture = gesture,
            danmaku = danmaku,
            navigation = navigation
        ),
        deviceDebug = deviceDebug,
    )
}

/**
 * 从显示指标组装设备调试块。
 */
fun buildSettingsShareDeviceDebugInfo(
    androidSdkInt: Int,
    androidRelease: String,
    securityPatch: String,
    manufacturer: String,
    brand: String,
    model: String,
    device: String,
    product: String,
    hardware: String,
    displayId: String,
    widthPixels: Int,
    heightPixels: Int,
    density: Float,
    densityDpi: Int,
    scaledDensity: Float,
    xdpi: Float,
    ydpi: Float,
    widthDp: Float,
    heightDp: Float,
    smallestWidthDp: Int,
    fontScale: Float,
    uiModeNight: Boolean,
    appVersionName: String,
    appVersionCode: Long,
): SettingsShareDeviceDebugInfo {
    return SettingsShareDeviceDebugInfo(
        androidSdkInt = androidSdkInt,
        androidRelease = androidRelease,
        securityPatch = securityPatch,
        manufacturer = manufacturer,
        brand = brand,
        model = model,
        device = device,
        product = product,
        hardware = hardware,
        displayId = displayId,
        widthPixels = widthPixels,
        heightPixels = heightPixels,
        density = density,
        densityDpi = densityDpi,
        scaledDensity = scaledDensity,
        xdpi = xdpi,
        ydpi = ydpi,
        widthDp = widthDp,
        heightDp = heightDp,
        smallestWidthDp = smallestWidthDp,
        fontScale = fontScale,
        uiModeNight = uiModeNight,
        appVersionName = appVersionName,
        appVersionCode = appVersionCode,
    )
}

fun resolveSettingsShareImportPreview(
    profile: SettingsShareProfile,
    definitions: List<SettingsShareEntryDefinition>
): SettingsShareImportPreview {
    val importableKeys = definitions.mapTo(linkedSetOf()) { it.storageKey }
    val allKeys = flattenSettingsShareSections(profile.sections).keys
    val importableSections = definitions
        .filter { definition -> allKeys.contains(definition.storageKey) }
        .map { it.section }
        .distinct()
    val skippedKeys = allKeys
        .filterNot { importableKeys.contains(it) }
        .sorted()

    return SettingsShareImportPreview(
        profileName = profile.profileName,
        importableSections = importableSections,
        skippedKeys = skippedKeys
    )
}

fun buildSettingsShareFileName(
    appVersion: String,
    epochMs: Long
): String {
    val timestamp = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneOffset.UTC)
    return "bilipai-settings-$appVersion-${timestamp.format(SETTINGS_SHARE_FILE_TIME_FORMATTER)}.json"
}
