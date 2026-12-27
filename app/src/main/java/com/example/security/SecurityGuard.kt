package com.example.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.BufferedReader
import java.io.File
import java.io.FileReader

/**
 * Runtime integrity and anti-tamper guard for financial/gameplay safety.
 * Distinguishes benign AOSP preview emulators from rooted devices,
 * root/hook manager apps (Magisk, SuperSU, Xposed/LSPosed), Frida hooks,
 * and active debuggers so legitimate users on emulators aren't falsely blocked
 * while tampered/rooted environments are blocked from gaming & wallet actions.
 */
object SecurityGuard {

    data class Report(
        val isSafe: Boolean,
        val isRooted: Boolean,
        val isHooked: Boolean,
        val isDebuggerAttached: Boolean,
        val isEmulator: Boolean,
        val reasons: List<String>
    ) {
        val primaryReason: String? get() = reasons.firstOrNull()
    }

    private val rootBinaryPaths = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su",
        "/system/xbin/daemonsu",
        "/sbin/magisk",
        "/system/bin/magisk"
    )

    private val dangerousPackages = listOf(
        "com.topjohnwu.magisk",
        "io.github.vvb2060.magisk",
        "eu.chainfire.supersu",
        "com.koushikdutta.superuser",
        "com.noshufou.android.su",
        "com.thirdparty.superuser",
        "de.robv.android.xposed.installer",
        "org.lsposed.manager",
        "org.meowcat.edxposed.manager",
        "com.saurik.substrate"
    )

    private val hookMapMarkers = listOf(
        "frida",
        "gum-js-loop",
        "xposed",
        "lsposed",
        "edxposed",
        "substrate",
        "magisk"
    )

    fun evaluate(context: Context?): Report {
        val reasons = mutableListOf<String>()
        val isEmu = detectEmulator()
        val rootManagerFound = context?.let { hasDangerousPackage(it) } == true
        val suBinaryFound = hasSuBinary()
        val testKeysOnRealDevice = !isEmu && (Build.TAGS?.contains("test-keys", ignoreCase = true) == true)
        val systemWritableOnRealDevice = !isEmu && isSystemMountWritable()
        val isRooted = rootManagerFound || (!isEmu && suBinaryFound) || testKeysOnRealDevice || systemWritableOnRealDevice

        val fridaOrXposed = hasHookMarkersInMaps() || hasHookClassesOrStack()
        val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()

        if (isRooted) {
            reasons.add(
                if (rootManagerFound) "Root/hook manager app detected"
                else "Rooted or modified device detected"
            )
        }
        if (fridaOrXposed) {
            reasons.add("Hooking or tampering framework detected")
        }
        if (debuggerAttached && !isEmu) {
            reasons.add("Active debugger attached")
        }

        val isSafe = reasons.isEmpty()
        return Report(
            isSafe = isSafe,
            isRooted = isRooted,
            isHooked = fridaOrXposed,
            isDebuggerAttached = debuggerAttached,
            isEmulator = isEmu,
            reasons = reasons
        )
    }

    private fun detectEmulator(): Boolean {
        val fp = Build.FINGERPRINT.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val manuf = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        val device = Build.DEVICE.orEmpty().lowercase()
        val product = Build.PRODUCT.orEmpty().lowercase()
        val hardware = Build.HARDWARE.orEmpty().lowercase()
        return fp.startsWith("generic") ||
            fp.startsWith("unknown") ||
            fp.contains("emu") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            manuf.contains("genymotion") ||
            (brand.startsWith("generic") && device.startsWith("generic")) ||
            product.contains("sdk_gphone") ||
            product.contains("emulator") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    private fun hasSuBinary(): Boolean {
        return try {
            rootBinaryPaths.any { path -> File(path).exists() }
        } catch (_: Exception) {
            false
        }
    }

    private fun hasDangerousPackage(context: Context): Boolean {
        val pm = context.packageManager
        return dangerousPackages.any { pkg ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun isSystemMountWritable(): Boolean {
        return try {
            BufferedReader(FileReader("/proc/mounts")).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val row = line ?: continue
                    val parts = row.split(" ")
                    if (parts.size >= 4 && parts[1] == "/system") {
                        val opts = parts[3].split(",")
                        if (opts.contains("rw")) return true
                    }
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun hasHookMarkersInMaps(): Boolean {
        return try {
            BufferedReader(FileReader("/proc/self/maps")).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    val lower = line.orEmpty().lowercase()
                    if (hookMapMarkers.any { marker -> lower.contains(marker) }) {
                        return true
                    }
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun hasHookClassesOrStack(): Boolean {
        val classes = listOf(
            "de.robv.android.xposed.XposedBridge",
            "com.saurik.substrate.MS\$2"
        )
        for (name in classes) {
            try {
                Class.forName(name)
                return true
            } catch (_: ClassNotFoundException) {
                // Safe
            } catch (_: Exception) {
                // Ignore
            }
        }
        return try {
            throw Exception("stack_check")
        } catch (e: Exception) {
            e.stackTrace.any { frame ->
                val cls = frame.className.lowercase()
                cls.contains("xposed") || cls.contains("frida") || cls.contains("substrate")
            }
        }
    }
}
