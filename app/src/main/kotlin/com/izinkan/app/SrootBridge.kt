package com.izinkan.app

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

data class BridgeResult(val ok: Boolean, val output: String)

/** Runs the bundled sroot helper (libsroot.so) to manage kernel's
 * temporary UID allowlist (admin prctl 0x3F91A7C3, reset on reboot). */
object SrootBridge {
    fun helper(context: Context): File =
        File(context.applicationInfo.nativeLibraryDir, "libsroot.so")

    fun run(context: Context, vararg args: String, timeoutMs: Long = 5000): BridgeResult {
        val bin = helper(context)
        if (!bin.canExecute()) {
            return BridgeResult(false, "libsroot.so tidak tersedia di nativeLibraryDir")
        }
        return try {
            val proc = ProcessBuilder(listOf(bin.absolutePath) + args)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly()
                BridgeResult(false, "helper timeout")
            } else {
                BridgeResult(proc.exitValue() == 0, out.ifEmpty { "ok" })
            }
        } catch (t: Throwable) {
            BridgeResult(false, t.message ?: "gagal menjalankan helper")
        }
    }

    /** exit code of --admin count is the count itself, so parse stdout
     * rather than relying on exitValue() == 0. */
    fun count(context: Context): Int? {
        val res = run(context, "--admin", "count")
        return res.output.lineSequence()
            .map { it.trim() }
            .lastOrNull { it.toIntOrNull() != null }
            ?.toIntOrNull()
    }

    /** Build G: returns the kernel's live allowlist (one UID per line).
     * Returns null on older kernels that lack admin-prctl LIST. */
    fun list(context: Context): List<Int>? {
        val res = run(context, "--admin", "list")
        if (!res.ok) return null
        return res.output.lineSequence()
            .map { it.trim() }
            .mapNotNull { it.toIntOrNull() }
            .toList()
    }

    fun add(context: Context, uid: Int): BridgeResult = run(context, "--admin", "add", uid.toString())

    fun del(context: Context, uid: Int): BridgeResult = run(context, "--admin", "del", uid.toString())

    fun clear(context: Context): BridgeResult = run(context, "--admin", "clear")
}
