package app.materialdrive.ui.drive

import app.materialdrive.core.media.MediaState

enum class DriveLayout { UPRIGHT, LANDSCAPE, LARGE_LANDSCAPE }

private const val LARGE_HEIGHT_DP = 520

fun driveLayout(widthDp: Int, heightDp: Int): DriveLayout = when {
    heightDp > widthDp -> DriveLayout.UPRIGHT
    heightDp < LARGE_HEIGHT_DP -> DriveLayout.LANDSCAPE
    else -> DriveLayout.LARGE_LANDSCAPE
}

const val MAP_WEIGHT_PHONE = 0.72f
const val MAP_WEIGHT_LARGE = 0.70f
const val UPRIGHT_MAP_WEIGHT = 0.65f

enum class MusicEmpty { NONE, PLAY_SOMETHING, GRANT_ACCESS }

fun musicEmpty(media: MediaState): MusicEmpty = when {
    !media.hasAccess -> MusicEmpty.GRANT_ACCESS
    media.title == null -> MusicEmpty.PLAY_SOMETHING
    else -> MusicEmpty.NONE
}

enum class TopRowPlacement { OVER_MAP, SPLIT }

fun topRowPlacement(panel: DrivePanel, layout: DriveLayout): TopRowPlacement =
    if (panel == DrivePanel.MAP || layout == DriveLayout.UPRIGHT) TopRowPlacement.OVER_MAP else TopRowPlacement.SPLIT
