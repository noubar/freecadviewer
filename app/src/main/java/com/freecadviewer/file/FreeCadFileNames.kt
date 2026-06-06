package com.freecadviewer.file

import java.util.Locale

object FreeCadFileNames {
    private const val MaxDisplayNameLength = 120
    private val UnsafeDisplayCharacters = Regex("""[\p{Cntrl}/\\]+""")

    fun isSupportedFreeCadName(displayName: String): Boolean {
        return displayName.trim().lowercase(Locale.US).endsWith(".fcstd")
    }

    fun safeDisplayName(displayName: String?): String {
        val cleaned = displayName
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.replace(UnsafeDisplayCharacters, "_")
            ?.trim()
            ?.take(MaxDisplayNameLength)
            .orEmpty()

        return cleaned.ifBlank { "Selected FreeCAD file.fcstd" }
    }
}
