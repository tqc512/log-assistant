package com.logassistant.app.data

import android.content.Context
import com.flyfishxu.kadb.Kadb
import com.flyfishxu.kadb.shell.AdbShellPacket
import com.logassistant.app.domain.CommandResult
import com.logassistant.app.domain.CommandSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

/**
 * Direct Android 11+ wireless-debugging transport.
 *
 * The user pairs this app with the device's own adbd using the pairing port and
 * six-digit code shown by Developer options. Shizuku is not involved in this path.
 */
class WirelessAdbCommandExecutor private constructor(
    private val host: String,
    private val connectPort: Int
) : CommandExecutor {

    override fun execute(command: CommandSpec, timeoutMs: Long): CommandResult {
        val started = System.currentTimeMillis()
        return runBlocking(Dispatchers.IO) {
            val adb = Kadb.create(host, connectPort)
            try {
                val response = adb.shell(command.asCommandLine())
                CommandResult(response.exitCode, response.output, response.errorOutput,
                    System.currentTimeMillis() - started)
            } finally {
                adb.close()
            }
        }
    }

    override fun stream(command: CommandSpec, output: OutputStream, deadlineMs: Long) {
        val adb = Kadb.create(host, connectPort)
        try {
            val shell = adb.openShell(command.asCommandLine())
            try {
                while (System.currentTimeMillis() < deadlineMs) {
                    val packet = shell.read()
                    when (packet) {
                        is AdbShellPacket.StdOut -> output.write(packet.payload)
                        is AdbShellPacket.StdError -> output.write(packet.payload)
                        is AdbShellPacket.Exit -> break
                    }
                    output.flush()
                }
            } finally {
                shell.close()
            }
        } finally {
            adb.close()
        }
    }

    override fun isAvailable(): Boolean = true

    override fun getDisplayName(): String = "无线 ADB shell（直接连接 adbd）"

    interface PairCallback {
        fun onResult(success: Boolean, message: String)
    }

    companion object {
        private const val PREFS = "log_assistant"
        private const val KEY_HOST = "wireless_adb_host"
        private const val KEY_CONNECT_PORT = "wireless_adb_connect_port"
        private const val KEY_ENABLED = "wireless_adb_enabled"

        @JvmStatic
        fun isConfigured(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_ENABLED, false)
                && prefs.getString(KEY_HOST, null).orEmpty().isNotBlank()
                && prefs.getInt(KEY_CONNECT_PORT, 0) > 0
        }

        @JvmStatic
        fun createIfConfigured(context: Context): CommandExecutor? {
            if (!isConfigured(context)) return null
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val host = prefs.getString(KEY_HOST, null).orEmpty()
            val port = prefs.getInt(KEY_CONNECT_PORT, 0)
            if (host.isBlank() || port <= 0) return null
            return WirelessAdbCommandExecutor(host, port)
        }

        @JvmStatic
        fun pairAndSave(
            context: Context,
            host: String,
            pairingPort: Int,
            pairingCode: String,
            connectPort: Int,
            callback: PairCallback
        ) {
            val appContext = context.applicationContext
            Executors.newSingleThreadExecutor().execute {
                try {
                    require(host.isNotBlank()) { "请输入设备 IP 地址" }
                    require(pairingPort in 1..65535) { "配对端口不正确" }
                    require(connectPort in 1..65535) { "连接端口不正确" }
                    require(pairingCode.matches(Regex("\\d{6}"))) { "配对码必须是 6 位数字" }
                    runBlocking(Dispatchers.IO) {
                        Kadb.pair(host.trim(), pairingPort, pairingCode, "日志助手")
                    }
                    val adb = Kadb.create(host.trim(), connectPort)
                    try {
                        val response = adb.shell("id")
                        check(response.exitCode == 0) {
                            response.allOutput.ifBlank { "无法连接到无线 ADB" }
                        }
                    } finally {
                        adb.close()
                    }
                    appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putString(KEY_HOST, host.trim())
                        .putInt(KEY_CONNECT_PORT, connectPort)
                        .putBoolean(KEY_ENABLED, true)
                        .apply()
                    callback.onResult(true, "无线 ADB 已连接，日志助手现在可以直接使用 adbd shell")
                } catch (error: Throwable) {
                    callback.onResult(false, "无线 ADB 连接失败：${error.message ?: error.javaClass.simpleName}")
                }
            }
        }

        @JvmStatic
        fun clear(context: Context) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove(KEY_HOST).remove(KEY_CONNECT_PORT).putBoolean(KEY_ENABLED, false).apply()
        }
    }
}
