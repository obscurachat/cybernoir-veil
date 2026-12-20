package org.torproject.android.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import org.torproject.android.util.sendIntentToService
import org.torproject.jni.TorService
import java.security.MessageDigest

/**
 * Cyber Noir Veil addition (not in upstream Orbot): lets the Cyber Noir messenger start or stop Tor.
 *
 * Security model: this activity is only honoured when it was launched with startActivityForResult
 * by the package [CYBER_NOIR_PACKAGE] AND that package is signed with the pinned Cyber Noir signing
 * certificate. Any other caller (or a plain startActivity, which has no calling activity) is
 * answered with RESULT_CANCELED and nothing happens. Result codes: RESULT_OK = done, RESULT_CANCELED = refused.
 */
class RemoteControlActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val allowed = callerIsCyberNoir()
        if (allowed) {
            val g0 = getSharedPreferences("veil_guard", MODE_PRIVATE)
            if (g0.getBoolean("fast_mode", true) && org.torproject.android.util.Prefs.smartConnect) org.torproject.android.util.Prefs.smartConnect = false
            when (intent?.action) {
                ACTION_START -> startActivity(
                    Intent(this, org.torproject.android.OrbotActivity::class.java)
                        .putExtra("veil_auto_connect", true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
                ACTION_STOP -> sendIntentToService(TorService.ACTION_STOP)
                else -> { setResult(RESULT_CANCELED); finish(); return }
            }
            val g = getSharedPreferences("veil_guard", MODE_PRIVATE)
            if (g.getBoolean("fast_mode", true) && org.torproject.android.util.Prefs.smartConnect) org.torproject.android.util.Prefs.smartConnect = false
            g.edit()
                .putLong("last_active_ms", System.currentTimeMillis()).apply()
            setResult(RESULT_OK)
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
    }

    @Suppress("DEPRECATION")
    private fun callerIsCyberNoir(): Boolean {
        val pkg = callingActivity?.packageName ?: return false
        if (pkg != CYBER_NOIR_PACKAGE) return false
        return try {
            val sigs: Array<android.content.pm.Signature>? = if (Build.VERSION.SDK_INT >= 28) {
                packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo?.apkContentsSigners
            } else {
                packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
            }
            if (sigs == null || sigs.size != 1) {
                false
            } else {
                sha256Hex(sigs[0].toByteArray()) == CYBER_NOIR_CERT_SHA256
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun sha256Hex(b: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    companion object {
        const val ACTION_START = "chat.cybernoir.veil.action.START_TOR"
        const val ACTION_STOP = "chat.cybernoir.veil.action.STOP_TOR"
        const val CYBER_NOIR_PACKAGE = "chat.cybernoir.app"
        // SHA-256 of the Cyber Noir signing certificate (same value as in SECURITY.md of the cybernoir repo)
        const val CYBER_NOIR_CERT_SHA256 =
            "5bf9798ee5204d5a312407c45de49e04345b494d5a73aca89277e66b73e4c499"
    }
}
