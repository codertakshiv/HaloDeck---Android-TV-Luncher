package com.auratv.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun observeInstalledApps(): Flow<List<AppInfo>> = callbackFlow {
        suspend fun emitApps() {
            trySend(loadInstalledApps())
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent?.data?.schemeSpecificPart?.let { AppIconCache.invalidatePackage(it) }
                launch(Dispatchers.IO) {
                    trySend(loadInstalledAppsSync())
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }

        emitApps()

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        loadInstalledAppsSync()
    }

    private fun loadInstalledAppsSync(): List<AppInfo> {
        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val mobileIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val tvResolveInfos = queryActivities(leanbackIntent)
        val mobileResolveInfos = queryActivities(mobileIntent)

        val appMap = linkedMapOf<String, AppInfo>()

        for (info in tvResolveInfos) {
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) continue
            val banner = runCatching {
                info.activityInfo.loadBanner(pm) ?: pm.getApplicationBanner(pkg)
            }.getOrNull()
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val isSystem = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            appMap[pkg] = AppInfo(
                packageName = pkg,
                label = label,
                isTvApp = true,
                isSystemApp = isSystem,
                banner = banner,
                icon = icon,
            )
        }

        for (info in mobileResolveInfos) {
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName || appMap.containsKey(pkg)) continue
            val banner = runCatching { pm.getApplicationBanner(pkg) }.getOrNull()
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val isSystem = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            appMap[pkg] = AppInfo(
                packageName = pkg,
                label = label,
                isTvApp = false,
                isSystemApp = isSystem,
                banner = banner,
                icon = icon,
            )
        }

        return appMap.values.sortedBy { it.label.lowercase() }
    }

    private fun queryActivities(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
