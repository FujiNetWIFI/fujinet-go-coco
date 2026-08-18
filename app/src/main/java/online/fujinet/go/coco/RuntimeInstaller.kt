package online.fujinet.go.coco

import android.content.Context
import android.content.res.AssetManager
import java.io.File

/**
 * Stages the bundled runtime trees from APK assets into writable directories:
 *
 *   assets/fujinet/{fnconfig.ini, data, SD}  (tools/fujinet/build-fujinet.sh)
 *     -> filesDir/fujinet   (the FujiNet runtime can chdir into and mutate this)
 *   assets/xroar/roms       (tools/xroar/build-xroar-core.sh)
 *     -> filesDir/xroar/roms (XRoar's -rompath: CoCo system + HDB-DOS Becker ROMs)
 */
class RuntimeInstaller(private val context: Context) {

    data class Paths(
        val runtimeRoot: String,
        val configPath: String,
        val sdPath: String,
        val dataPath: String,
        val romPath: String,
    )

    fun install(force: Boolean = false): Paths {
        val fujinetRoot = File(context.filesDir, "fujinet")
        if (force || !File(fujinetRoot, "fnconfig.ini").exists()) {
            copyAssetDir("fujinet", fujinetRoot)
        }

        val romDir = File(File(context.filesDir, "xroar"), "roms")
        ensureShippedRoms(context, romDir)

        return Paths(
            runtimeRoot = fujinetRoot.absolutePath,
            configPath = File(fujinetRoot, "fnconfig.ini").absolutePath,
            sdPath = File(fujinetRoot, "SD").absolutePath,
            dataPath = File(fujinetRoot, "data").absolutePath,
            romPath = romDir.absolutePath,
        )
    }

    companion object {
        /**
         * Stages each assets/xroar/roms entry that is missing on disk. The
         * old whole-dir "copy only when empty" guard broke once a user
         * imported a ROM before first boot: the dir was non-empty, so the
         * shipped HDB-DOS ROMs never staged and DriveWire was dead. Per-file
         * fill-missing never overwrites a user import (they share basenames
         * in dev builds) and tolerates an absent asset dir (release builds
         * ship only hdbdw3*; dev -PcocoRoms builds also ship the BASIC ROMs).
         */
        fun ensureShippedRoms(context: Context, dest: File) {
            dest.mkdirs()
            val entries = try {
                context.assets.list("xroar/roms") ?: emptyArray()
            } catch (_: Exception) {
                emptyArray()
            }
            for (name in entries) {
                val f = File(dest, name)
                if (f.exists()) continue
                try {
                    context.assets.open("xroar/roms/$name").use { input ->
                        f.outputStream().use { output -> input.copyTo(output) }
                    }
                } catch (_: Exception) {
                    // Unreadable entry -- leave it missing rather than crash.
                }
            }
        }
    }

    private fun copyAssetDir(assetPath: String, dest: File) {
        val assets: AssetManager = context.assets
        val entries = assets.list(assetPath) ?: emptyArray()
        if (entries.isEmpty()) {
            // It's a file, not a directory.
            dest.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            return
        }
        dest.mkdirs()
        for (entry in entries) {
            copyAssetDir("$assetPath/$entry", File(dest, entry))
        }
    }
}
