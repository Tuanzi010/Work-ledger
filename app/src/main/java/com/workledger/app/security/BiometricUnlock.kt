package com.workledger.app.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

object BiometricUnlock {
    fun isAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val manager = context.getSystemService(KeyguardManager::class.java) ?: return false
        if (!manager.isDeviceSecure) return false
        val packageManager = context.packageManager
        if (packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)) {
            return true
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            (
                packageManager.hasSystemFeature(PackageManager.FEATURE_FACE) ||
                    packageManager.hasSystemFeature(PackageManager.FEATURE_IRIS)
                )
    }

    /**
     * 使用系统 BiometricPrompt，不引入额外依赖。
     * 失败或取消后界面仍保留 PIN 输入作为回退。
     */
    fun authenticate(
        activity: Activity,
        negativeLabel: String = "改用 PIN",
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        if (!isAvailable(activity)) {
            onFailure("此设备不支持生物识别")
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFailure("此系统版本不支持生物识别")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(
                result: BiometricPrompt.AuthenticationResult?,
            ) {
                onSuccess()
            }

            override fun onAuthenticationError(
                errorCode: Int,
                errString: CharSequence?,
            ) {
                onFailure(errString?.toString().orEmpty())
            }
        }
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle("解锁记一笔")
            .setSubtitle("使用指纹或面容继续")
            .setNegativeButton(
                negativeLabel,
                executor,
                DialogInterface.OnClickListener { _, _ ->
                    onFailure("已取消生物识别")
                },
            )
            .build()
        runCatching {
            prompt.authenticate(CancellationSignal(), executor, callback)
        }
            .onFailure { onFailure("生物识别启动失败") }
    }
}
