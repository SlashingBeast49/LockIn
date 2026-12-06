package com.lockin.nobrainrot.detector

import com.lockin.nobrainrot.data.model.SupportedApp

data class RectBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val isValid: Boolean get() = width > 0 && height > 0
}

/**
 * Immutable, privacy-safe structural snapshot of an accessibility node.
 * Password nodes are scrubbed before snapshot creation.
 */
data class AccessibilityNodeSnapshot(
    val viewIdResourceName: String?,
    val className: String?,
    val text: String?,
    val contentDescription: String?,
    val boundsInScreen: RectBounds,
    val isSelected: Boolean,
    val isChecked: Boolean = false,
    val isVisibleToUser: Boolean,
    val isPassword: Boolean,
    val children: List<AccessibilityNodeSnapshot> = emptyList()
) {
    val shortViewId: String?
        get() = viewIdResourceName
            ?.substringAfterLast(":id/", missingDelimiterValue = viewIdResourceName)
            ?.lowercase()

    val isEditableInput: Boolean
        get() = className?.endsWith("EditText", ignoreCase = true) == true
}

sealed interface DetectionResult {
    data object None : DetectionResult

    data class FullScreenShortForm(
        val app: SupportedApp,
        val reason: String
    ) : DetectionResult

    data class InlineShortFormRegions(
        val app: SupportedApp,
        val regions: List<RectBounds>,
        val reason: String
    ) : DetectionResult
}
