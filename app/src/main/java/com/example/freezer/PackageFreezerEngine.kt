package com.example.freezer

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.File

@Immutable
enum class FreezerBackend {
    NONE,
    SHIZUKU,
    ROOT
}

@Immutable
enum class PackageFreezeState {
    UNKNOWN,
    NOT_INSTALLED,
    ACTIVE,
    FROZEN
}

@Immutable
data class FreezePackageStatus(
    val packageName: String,
    val labelRu: String,
    val labelEn: String,
    val descriptionRu: String,
    val descriptionEn: String,
    val isBuiltIn: Boolean,
    val state: PackageFreezeState = PackageFreezeState.UNKNOWN
)

@Immutable
data class FreezerEnvironment(
    val shizukuInstalled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuPermissionGranted: Boolean = false,
    val rootAvailable: Boolean = false,
    val activeBackend: FreezerBackend = FreezerBackend.NONE,
    val packages: List<FreezePackageStatus> = emptyList(),
    val isBusy: Boolean = false
)

data class FreezerOpResult(
    val success: Boolean,
    val messageRu: String,
    val messageEn: String
)

object EssentialKeyPresets {
    val builtIn: List<FreezePackageStatus> = listOf(
        FreezePackageStatus(
            packageName = "com.nothing.ntessentialspace",
            labelRu = "Essential Space",
            labelEn = "Essential Space",
            descriptionRu = "Основное заводское действие кнопки",
            descriptionEn = "Primary factory button handler",
            isBuiltIn = true
        ),
        FreezePackageStatus(
            packageName = "com.nothing.ntessentialrecorder",
            labelRu = "Essential Recorder",
            labelEn = "Essential Recorder",
            descriptionRu = "Запись голоса и скриншотов по удержанию",
            descriptionEn = "Voice & screenshot capture service",
            isBuiltIn = true
        ),
        FreezePackageStatus(
            packageName = "com.nothing.essentialspace",
            labelRu = "Essential Space (alt)",
            labelEn = "Essential Space (alt)",
            descriptionRu = "Альтернативный пакет на части сборок OS",
            descriptionEn = "Alternate package on select OS builds",
            isBuiltIn = true
        ),
        FreezePackageStatus(
            packageName = "com.nothing.essentialintelligence",
            labelRu = "Essential Intelligence",
            labelEn = "Essential Intelligence",
            descriptionRu = "Фоновый ИИ-модуль кнопки",
            descriptionEn = "Background AI module for the key",
            isBuiltIn = true
        ),
        FreezePackageStatus(
            packageName = "com.nothing.essentialapps",
            labelRu = "Essential Apps",
            labelEn = "Essential Apps",
            descriptionRu = "Доп. пакет интеграции Nothing OS",
            descriptionEn = "Extra Nothing OS integration module",
            isBuiltIn = true
        )
    )

    private val packageRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    fun isValidPackageName(name: String): Boolean = packageRegex.matches(name.trim())

    fun adbFreezeCommand(packages: List<String>): String =
        packages.filter(::isValidPackageName)
            .joinToString("\n") { "adb shell pm disable-user --user 0 $it" }

    fun adbRestoreCommand(packages: List<String>): String =
        packages.filter(::isValidPackageName)
            .joinToString("\n") { "adb shell pm enable --user 0 $it" }
}

/**
 * Built-in Hail-style package freezer supporting Shizuku (no-root) and Root fallback.
 * Never requests QUERY_ALL_PACKAGES; relies on targeted <queries> plus privileged pm checks.
 */
class PackageFreezerEngine(private val context: Context) {

    private val _shizukuReady = MutableStateFlow(false)
    val shizukuReady: StateFlow<Boolean> = _shizukuReady.asStateFlow()

    @Volatile
    private var shellService: IFreezerShellService? = null
    @Volatile
    private var serviceConnection: ServiceConnection? = null
    @Volatile
    private var listenersRegistered = false

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        _shizukuReady.value = true
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _shizukuReady.value = false
        shellService = null
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_CODE && grantResult == PackageManager.PERMISSION_GRANTED) {
                _shizukuReady.value = true
            }
        }

    fun register() {
        if (listenersRegistered) return
        listenersRegistered = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
    }

    fun unregister() {
        if (!listenersRegistered) return
        listenersRegistered = false
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        }
        unbindServiceSafely()
    }

    fun requestShizukuPermission(): Boolean {
        return try {
            if (!isShizukuRunning() || Shizuku.isPreV11()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                true
            } else {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_CODE)
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun inspectEnvironment(customPackages: List<String>): FreezerEnvironment =
        withContext(Dispatchers.IO) {
            val shizukuInstalled = isPackageInstalled(SHIZUKU_PACKAGE)
            val shizukuRunning = isShizukuRunning()
            val shizukuGranted = shizukuRunning && hasShizukuPermission()
            val rootAvailable = detectRootBinary()

            val backend = when {
                shizukuGranted -> FreezerBackend.SHIZUKU
                rootAvailable -> FreezerBackend.ROOT
                else -> FreezerBackend.NONE
            }

            val allItems = EssentialKeyPresets.builtIn + customPackages
                .filter(EssentialKeyPresets::isValidPackageName)
                .distinct()
                .filter { pkg -> EssentialKeyPresets.builtIn.none { it.packageName == pkg } }
                .map { pkg ->
                    FreezePackageStatus(
                        packageName = pkg,
                        labelRu = pkg.substringAfterLast('.'),
                        labelEn = pkg.substringAfterLast('.'),
                        descriptionRu = "Пользовательский пакет",
                        descriptionEn = "Custom package",
                        isBuiltIn = false
                    )
                }

            val service = if (backend == FreezerBackend.SHIZUKU) ensureUserService() else null

            val resolved = allItems.map { item ->
                val state = when {
                    service != null -> mapServiceState(runCatching { service.getPackageState(item.packageName) }.getOrDefault(-1))
                    backend == FreezerBackend.ROOT -> queryStateViaRoot(item.packageName)
                    else -> queryStateViaPackageManager(item.packageName)
                }
                item.copy(state = state)
            }

            FreezerEnvironment(
                shizukuInstalled = shizukuInstalled,
                shizukuRunning = shizukuRunning,
                shizukuPermissionGranted = shizukuGranted,
                rootAvailable = rootAvailable,
                activeBackend = backend,
                packages = resolved,
                isBusy = false
            )
        }

    suspend fun setPackageFrozen(packageName: String, freeze: Boolean): FreezerOpResult =
        withContext(Dispatchers.IO) {
            val pkg = packageName.trim()
            if (!EssentialKeyPresets.isValidPackageName(pkg)) {
                return@withContext FreezerOpResult(
                    success = false,
                    messageRu = "Некорректное имя пакета",
                    messageEn = "Invalid package name"
                )
            }

            val enable = !freeze
            // Prefer Shizuku (no-root)
            if (isShizukuRunning() && hasShizukuPermission()) {
                val service = ensureUserService()
                if (service != null) {
                    val code = runCatching { service.setPackageEnabled(pkg, enable) }.getOrDefault(-1)
                    if (code == 0) {
                        return@withContext FreezerOpResult(
                            success = true,
                            messageRu = if (freeze) "Заморожено через Shizuku: $pkg" else "Восстановлено: $pkg",
                            messageEn = if (freeze) "Frozen via Shizuku: $pkg" else "Restored: $pkg"
                        )
                    }
                }
            }

            // Fallback: Root (su)
            if (detectRootBinary()) {
                val ok = runPmViaRoot(pkg, enable)
                if (ok) {
                    return@withContext FreezerOpResult(
                        success = true,
                        messageRu = if (freeze) "Заморожено через Root: $pkg" else "Восстановлено: $pkg",
                        messageEn = if (freeze) "Frozen via Root: $pkg" else "Restored: $pkg"
                    )
                }
            }

            FreezerOpResult(
                success = false,
                messageRu = "Подключите Shizuku (или Root), чтобы заморозить пакет",
                messageEn = "Grant Shizuku (or Root) access to freeze packages"
            )
        }

    suspend fun setBatchFrozen(packages: List<String>, freeze: Boolean): FreezerOpResult =
        withContext(Dispatchers.IO) {
            val valid = packages.filter(EssentialKeyPresets::isValidPackageName).distinct()
            if (valid.isEmpty()) {
                return@withContext FreezerOpResult(
                    success = false,
                    messageRu = "Нет доступных пакетов",
                    messageEn = "No target packages available"
                )
            }
            var changed = 0
            var lastErr: FreezerOpResult? = null
            for (pkg in valid) {
                val res = setPackageFrozen(pkg, freeze)
                if (res.success) changed++ else lastErr = res
            }
            if (changed > 0) {
                FreezerOpResult(
                    success = true,
                    messageRu = if (freeze) "Заморожено пакетов: $changed" else "Восстановлено пакетов: $changed",
                    messageEn = if (freeze) "Frozen $changed package(s)" else "Restored $changed package(s)"
                )
            } else {
                lastErr ?: FreezerOpResult(
                    success = false,
                    messageRu = "Не удалось изменить состояние пакетов",
                    messageEn = "Could not update package states"
                )
            }
        }

    private suspend fun ensureUserService(): IFreezerShellService? {
        shellService?.takeIf { it.asBinder().isBinderAlive }?.let { return it }
        return try {
            val deferred = CompletableDeferred<IFreezerShellService?>()
            val args = Shizuku.UserServiceArgs(
                ComponentName(context.packageName, FreezerShellService::class.java.name)
            )
                .daemon(false)
                .processNameSuffix("freezer")
                .debuggable(BuildConfig.DEBUG)
                .version(BuildConfig.VERSION_CODE)

            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    val iface = binder?.let { IFreezerShellService.Stub.asInterface(it) }
                    shellService = iface
                    if (!deferred.isCompleted) deferred.complete(iface)
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    shellService = null
                    if (!deferred.isCompleted) deferred.complete(null)
                }
            }
            serviceConnection = connection
            withContext(Dispatchers.Main) {
                Shizuku.bindUserService(args, connection)
            }
            withTimeoutOrNull(4_000L) { deferred.await() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun unbindServiceSafely() {
        val conn = serviceConnection ?: return
        runCatching {
            val args = Shizuku.UserServiceArgs(
                ComponentName(context.packageName, FreezerShellService::class.java.name)
            ).processNameSuffix("freezer")
            Shizuku.unbindUserService(args, conn, true)
        }
        serviceConnection = null
        shellService = null
    }

    private fun isShizukuRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    private fun hasShizukuPermission(): Boolean = try {
        !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    private fun isPackageInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: Throwable) {
        false
    }

    private fun queryStateViaPackageManager(pkg: String): PackageFreezeState = try {
        val info = context.packageManager.getApplicationInfo(pkg, 0)
        if (info.enabled) PackageFreezeState.ACTIVE else PackageFreezeState.FROZEN
    } catch (_: PackageManager.NameNotFoundException) {
        PackageFreezeState.NOT_INSTALLED
    } catch (_: Throwable) {
        PackageFreezeState.UNKNOWN
    }

    private fun queryStateViaRoot(pkg: String): PackageFreezeState {
        if (!EssentialKeyPresets.isValidPackageName(pkg)) return PackageFreezeState.UNKNOWN
        return try {
            val disabled = execRootCommand("pm list packages -d $pkg")
            if (disabled.lines().any { it.trim() == "package:$pkg" }) return PackageFreezeState.FROZEN
            val enabled = execRootCommand("pm list packages -e $pkg")
            if (enabled.lines().any { it.trim() == "package:$pkg" }) return PackageFreezeState.ACTIVE
            PackageFreezeState.NOT_INSTALLED
        } catch (_: Throwable) {
            queryStateViaPackageManager(pkg)
        }
    }

    private fun runPmViaRoot(pkg: String, enable: Boolean): Boolean {
        if (!EssentialKeyPresets.isValidPackageName(pkg)) return false
        return try {
            val cmd = if (enable) "pm enable --user 0 $pkg" else "pm disable-user --user 0 $pkg"
            val process = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
            process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor() == 0
        } catch (_: Throwable) {
            false
        }
    }

    private fun execRootCommand(cmd: String): String {
        val process = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()
        return out
    }

    private fun detectRootBinary(): Boolean {
        val paths = arrayOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/vendor/bin/su",
            "/system/app/Superuser.apk"
        )
        return paths.any { runCatching { File(it).exists() }.getOrDefault(false) }
    }

    private fun mapServiceState(code: Int): PackageFreezeState = when (code) {
        FreezerShellService.STATE_NOT_INSTALLED -> PackageFreezeState.NOT_INSTALLED
        FreezerShellService.STATE_ACTIVE -> PackageFreezeState.ACTIVE
        FreezerShellService.STATE_FROZEN -> PackageFreezeState.FROZEN
        else -> PackageFreezeState.UNKNOWN
    }

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val SHIZUKU_PERMISSION_CODE = 4201
    }
}
