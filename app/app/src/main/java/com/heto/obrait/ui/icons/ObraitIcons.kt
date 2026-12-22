package com.heto.obrait.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's whole icon set, drawn locally.
 *
 * The Material icons artifact ships ~87 MB of vectors, which dominated both the APK and the
 * dex step on a small build machine. These are the same silhouettes the screens need, at the
 * same 24dp grid, so `Icon(...)` tints them exactly like any other vector.
 */
object ObraitIcons {

    private fun build(name: String, path: String, evenOdd: Boolean = false): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(path),
            fill = SolidColor(Color.Black),
            pathFillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
        ).build()

    // --- navigation ---
    val Home: ImageVector by lazy {
        build("Home", "M12,3 L21,10.6 V21 H14.2 V14.6 H9.8 V21 H3 V10.6 Z")
    }
    val Explore: ImageVector by lazy {
        build(
            "Explore",
            "M12,2 A10,10 0 1,0 12,22 A10,10 0 1,0 12,2 Z " +
                "M12,4 A8,8 0 1,1 12,20 A8,8 0 1,1 12,4 Z " +
                "M15.6,8.4 L10.4,10.4 L8.4,15.6 L13.6,13.6 Z",
            evenOdd = true,
        )
    }
    val LibraryMusic: ImageVector by lazy {
        build(
            "LibraryMusic",
            "M3,5 h2.5 v14 H3 Z M7.5,5 h2.5 v14 H7.5 Z " +
                "M18,5.2 L21,4.4 V14 a2.6,2.6 0 1,1 -1.8,-2.5 V7.2 L16.2,7.9 V15 a2.6,2.6 0 1,1 -1.8,-2.5 V6 Z",
        )
    }
    val Person: ImageVector by lazy {
        build(
            "Person",
            "M12,4 A4,4 0 1,0 12,12 A4,4 0 1,0 12,4 Z " +
                "M12,13.4 C7.6,13.4 4.5,15.7 4.5,18.6 V21 H19.5 V18.6 C19.5,15.7 16.4,13.4 12,13.4 Z",
        )
    }
    val Search: ImageVector by lazy {
        build(
            "Search",
            "M10.5,3 A7.5,7.5 0 1,0 10.5,18 A7.5,7.5 0 1,0 10.5,3 Z " +
                "M10.5,5.2 A5.3,5.3 0 1,1 10.5,15.8 A5.3,5.3 0 1,1 10.5,5.2 Z " +
                "M15.9,14.5 L17.6,12.8 L22,17.2 L20.3,18.9 Z",
            evenOdd = true,
        )
    }

    // --- player ---
    val PlayArrow: ImageVector by lazy { build("PlayArrow", "M8,5 L19,12 L8,19 Z") }
    val Pause: ImageVector by lazy {
        build("Pause", "M7,5 h3.4 v14 H7 Z M13.6,5 h3.4 v14 h-3.4 Z")
    }
    val SkipNext: ImageVector by lazy {
        build("SkipNext", "M6,5 L16,12 L6,19 Z M17.4,5 h1.9 v14 h-1.9 Z")
    }
    val SkipPrevious: ImageVector by lazy {
        build("SkipPrevious", "M18,5 L8,12 L18,19 Z M4.7,5 h1.9 v14 H4.7 Z")
    }

    // --- chrome ---
    val ArrowBack: ImageVector by lazy {
        // Points right: the app is RTL, so "back" moves toward the right edge.
        build("ArrowBack", "M20,10.9 H8.6 L13.2,6.3 L11.8,4.9 L4.8,11.9 L11.8,18.9 L13.2,17.5 L8.6,12.9 H20 Z")
    }
    val KeyboardArrowDown: ImageVector by lazy {
        build("KeyboardArrowDown", "M12,16.2 L5,9.2 h14 Z")
    }
    val Verified: ImageVector by lazy {
        build(
            "Verified",
            "M12,2 A10,10 0 1,0 12,22 A10,10 0 1,0 12,2 Z " +
                "M12,4.2 A7.8,7.8 0 1,1 12,19.8 A7.8,7.8 0 1,1 12,4.2 Z " +
                "M10.9,15.4 L7.6,12.1 L9,10.7 L10.9,12.6 L15.5,8 L16.9,9.4 Z",
            evenOdd = true,
        )
    }

    // --- actions ---
    val Favorite: ImageVector by lazy {
        build("Favorite", "M12,21 C12,21 3,14.7 3,8.9 A5.1,5.1 0 0,1 12,6.1 A5.1,5.1 0 0,1 21,8.9 C21,14.7 12,21 12,21 Z")
    }
    val FavoriteBorder: ImageVector by lazy {
        build(
            "FavoriteBorder",
            "M12,21 C12,21 3,14.7 3,8.9 A5.1,5.1 0 0,1 12,6.1 A5.1,5.1 0 0,1 21,8.9 C21,14.7 12,21 12,21 Z " +
                "M12,18.2 C14.9,15.7 18.8,11.6 18.8,9 A2.9,2.9 0 0,0 13.6,7.3 L12,9 L10.4,7.3 A2.9,2.9 0 0,0 5.2,9 C5.2,11.6 9.1,15.7 12,18.2 Z",
            evenOdd = true,
        )
    }
    val Download: ImageVector by lazy {
        build("Download", "M11,3 h2 v8.8 l3.5,-3.5 l1.4,1.4 L12,15.6 L6.1,9.7 L7.5,8.3 L11,11.8 Z M5,18.4 h14 v2 H5 Z")
    }
    val DownloadDone: ImageVector by lazy {
        build(
            "DownloadDone",
            "M12,2 A10,10 0 1,0 12,22 A10,10 0 1,0 12,2 Z " +
                "M12,4.2 A7.8,7.8 0 1,1 12,19.8 A7.8,7.8 0 1,1 12,4.2 Z " +
                "M10.9,15.4 L7.6,12.1 L9,10.7 L10.9,12.6 L15.5,8 L16.9,9.4 Z",
            evenOdd = true,
        )
    }
    val Upload: ImageVector by lazy {
        build("Upload", "M11,21 h2 v-8.8 l3.5,3.5 l1.4,-1.4 L12,8.4 L6.1,14.3 L7.5,15.7 L11,12.2 Z M5,4 h14 v2 H5 Z")
    }
    val DeleteOutline: ImageVector by lazy {
        build(
            "DeleteOutline",
            "M9,3 h6 v2 H9 Z M4,6 h16 v2 H4 Z M6,9 h12 v12 H6 Z M8,11 v8 h8 v-8 Z",
            evenOdd = true,
        )
    }
    val QueueMusic: ImageVector by lazy {
        build(
            "QueueMusic",
            "M3,6 h11 v2 H3 Z M3,11 h11 v2 H3 Z M3,16 h7 v2 H3 Z " +
                "M19.5,5.4 V14 a2.6,2.6 0 1,1 -1.8,-2.5 V7.6 L16,8.2 V15 a2.6,2.6 0 1,1 -1.8,-2.5 V6.4 Z",
        )
    }
    val Groups: ImageVector by lazy {
        build(
            "Groups",
            "M8,4.6 A3.2,3.2 0 1,0 8,11 A3.2,3.2 0 1,0 8,4.6 Z " +
                "M8,12.5 C4.4,12.5 2,14.4 2,16.8 V19 h12 v-2.2 C14,14.4 11.6,12.5 8,12.5 Z " +
                "M16.6,5.6 A2.8,2.8 0 1,0 16.6,11.2 A2.8,2.8 0 1,0 16.6,5.6 Z " +
                "M16.6,12.7 C16,12.7 15.4,12.8 14.8,13 C16.2,14.1 17,15.5 17,17 V19 h5 v-2 C22,14.7 19.7,12.7 16.6,12.7 Z",
        )
    }
    val Radio: ImageVector by lazy {
        build(
            "Radio",
            "M12,7.4 A7.1,7.1 0 1,0 12,21.6 A7.1,7.1 0 1,0 12,7.4 Z " +
                "M12,9.4 A5.1,5.1 0 1,1 12,19.6 A5.1,5.1 0 1,1 12,9.4 Z " +
                "M12,12 A2.5,2.5 0 1,0 12,17 A2.5,2.5 0 1,0 12,12 Z " +
                "M12,7.4 L15.4,2.6 H12.9 L12,5.1 Z",
            evenOdd = true,
        )
    }
    val HowToVote: ImageVector by lazy {
        build(
            "HowToVote",
            "M5,10 h14 v11 H5 Z M7,12 v7 h10 v-7 Z " +
                "M11.6,18.1 L9.2,15.7 L10.4,14.5 L11.6,15.7 L15.1,12.2 L16.3,13.4 Z",
            evenOdd = true,
        )
    }
    val AudioFile: ImageVector by lazy {
        build(
            "AudioFile",
            "M6,2 h8 l4,4 v16 H6 Z M8,4 v16 h8 V7.2 H13.4 V4 Z " +
                "M13.4,12.4 V16 a1.8,1.8 0 1,1 -1.3,-1.7 V11 Z",
            evenOdd = true,
        )
    }
    val Image: ImageVector by lazy {
        build(
            "Image",
            "M3,5 h18 v14 H3 Z M5,7 v10 h14 V7 Z " +
                "M8.5,15 L11,11.6 L13,14 L15,11.2 L17,15 Z " +
                "M8,8.6 A1.4,1.4 0 1,0 8,11.4 A1.4,1.4 0 1,0 8,8.6 Z",
            evenOdd = true,
        )
    }
}
