package ai.elimu.appstore.util

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.pm.PackageInfoCompat
import timber.log.Timber
import java.io.File

object InstallationHelper {
    /**
     * Checks if an APK file has been installed on the device or not.
     */
    @JvmStatic
    fun isApplicationInstalled(packageName: String, context: Context): Boolean {
        val packageManager = context.packageManager
        try {
            packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
        } catch (e: PackageManager.NameNotFoundException) {
            Timber.w(e)
            return false
        }
        return true
    }

    /**
     * Gets the `versionCode` of an APK that has already been installed on the device.
     *
     *
     *
     * Returns `0` if no APK with the `packageName` has been installed on the device.
     */
    @JvmStatic
    fun getVersionCodeOfInstalledApplication(packageName: String, context: Context): Int {
        try {
            val packageInfo = context.packageManager.getPackageInfo(packageName, 0)
            val longVersionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
            val versionCode = longVersionCode.toInt()
            return versionCode
        } catch (e: PackageManager.NameNotFoundException) {
            Timber.e(e)
            return 0
        }
    }

    /**
     * Gets the `versionName` of an APK that has already been installed on the device.
     *
     * Returns `null` if no APK with the `packageName` has been installed on the device.
     */
    @JvmStatic
    fun getVersionNameOfInstalledApplication(packageName: String, context: Context): String? {
        return try {
            context.packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: PackageManager.NameNotFoundException) {
            Timber.w(e)
            null
        }
    }

    /**
     * Gets the size (in bytes) of the APK file of an application that has been installed on the
     * device.
     *
     * Returns `null` if no APK with the `packageName` has been installed on the device.
     */
    @JvmStatic
    fun getApkSizeOfInstalledApplication(packageName: String, context: Context): Long? {
        return try {
            val applicationInfo = context.packageManager.getApplicationInfo(packageName, 0)
            File(applicationInfo.sourceDir).length()
        } catch (e: PackageManager.NameNotFoundException) {
            Timber.w(e)
            null
        }
    }
}
