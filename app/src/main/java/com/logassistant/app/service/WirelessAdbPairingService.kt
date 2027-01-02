package com.logassistant.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.text.TextUtils
import android.util.Log
import android.app.RemoteInput
import com.flyfishxu.kadb.mdns.KadbMdnsAndroid
import com.flyfishxu.kadb.mdns.MdnsDiscoveryState
import com.logassistant.app.R
import com.logassistant.app.data.WirelessAdbCommandExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Shizuku-style wireless debugging pairing service.
 *
 * The activity only starts discovery. The pairing code is entered in a
 * notification RemoteInput action, so leaving the activity does not discard
 * the workflow and no pairing code is ever placed in an activity field.
 */
class WirelessAdbPairingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mdns: KadbMdnsAndroid? = null
    private var lastEndpointKey: String? = null
    private var pendingPairingCode: String? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startDiscovery()
            ACTION_REPLY -> receivePairingCode(intent)
            ACTION_STOP -> stopPairing()
        }
        return START_REDELIVER_INTENT
    }

    private fun startDiscovery() {
        if (mdns != null) {
            notifyCodeInputFromPending()
            return
        }

        val searching = searchingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, searching, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, searching)
        }

        val discovery = KadbMdnsAndroid(applicationContext)
        mdns = discovery
        // Show the RemoteInput action immediately. mDNS can take several
        // seconds on an emulator or a busy Wi-Fi network, but the user already
        // has the six-digit code in front of them.
        notifyCodeInputFromPending()
        discovery.start()
        scope.launch {
            try {
                discovery.state.collect { state -> handleDiscoveryState(state) }
            } catch (error: Throwable) {
                Log.w(TAG, "wireless ADB mDNS stopped", error)
                publishFailure("无线调试发现失败，请确认无线调试已打开")
            }
        }
    }

    private fun handleDiscoveryState(state: MdnsDiscoveryState) {
        val pair = state.pairDevices.firstOrNull() ?: return
        val connect = state.connectDevices.firstOrNull { it.host == pair.host }
            ?: state.connectDevices.firstOrNull()
            ?: return
        val key = "${pair.host}:${pair.port}/${connect.host}:${connect.port}"
        if (TextUtils.equals(lastEndpointKey, key)) return
        lastEndpointKey = key
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PAIR_HOST, pair.host)
            .putInt(KEY_PAIR_PORT, pair.port)
            .putString(KEY_CONNECT_HOST, connect.host)
            .putInt(KEY_CONNECT_PORT, connect.port)
            .apply()
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            codeInputNotification(pair, connect)
        )
        val code = pendingPairingCode
        if (!code.isNullOrBlank()) {
            pendingPairingCode = null
            pairWithEndpoint(pair.host, pair.port, connect.host, connect.port, code)
        }
    }

    private fun receivePairingCode(intent: Intent) {
        val results = RemoteInput.getResultsFromIntent(intent)
        val endpoint = results
            ?.getCharSequence(REMOTE_INPUT_ENDPOINT_KEY)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (endpoint.isNotBlank()) {
            receiveEndpoint(endpoint)
            return
        }
        val code = results
            ?.getCharSequence(REMOTE_INPUT_KEY)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (!code.matches(Regex("\\d{6}"))) {
            notifyCodeInputFromPending("配对码必须是 6 位数字")
            return
        }

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val host = prefs.getString(KEY_PAIR_HOST, null).orEmpty()
        val pairingPort = prefs.getInt(KEY_PAIR_PORT, 0)
        val connectHost = prefs.getString(KEY_CONNECT_HOST, host).orEmpty()
        val connectPort = prefs.getInt(KEY_CONNECT_PORT, 0)
        if (host.isBlank() || pairingPort <= 0 || connectPort <= 0) {
            pendingPairingCode = code
            notifyCodeInputFromPending("已收到配对码，正在等待无线调试端点…")
            return
        }

        pairWithEndpoint(host, pairingPort, connectHost, connectPort, code)
    }

    private fun receiveEndpoint(value: String) {
        val match = Regex("^([^:]+):(\\d+):(\\d+)$").matchEntire(value)
        if (match == null) {
            notifyCodeInputFromPending("端点格式应为 IP:配对端口:连接端口")
            return
        }
        val host = match.groupValues[1].trim()
        val pairingPort = match.groupValues[2].toIntOrNull() ?: 0
        val connectPort = match.groupValues[3].toIntOrNull() ?: 0
        if (host.isBlank() || pairingPort !in 1..65535 || connectPort !in 1..65535) {
            notifyCodeInputFromPending("端口范围应为 1 到 65535")
            return
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_PAIR_HOST, host)
            .putInt(KEY_PAIR_PORT, pairingPort)
            .putString(KEY_CONNECT_HOST, host)
            .putInt(KEY_CONNECT_PORT, connectPort)
            .apply()
        val code = pendingPairingCode
        if (!code.isNullOrBlank()) {
            pendingPairingCode = null
            pairWithEndpoint(host, pairingPort, host, connectPort, code)
        } else {
            notifyCodeInputFromPending("端点已保存，请继续输入 6 位配对码")
        }
    }

    private fun pairWithEndpoint(host: String, pairingPort: Int, connectHost: String, connectPort: Int, code: String) {
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            workingNotification()
        )
        WirelessAdbCommandExecutor.pairAndSave(
            this,
            host,
            pairingPort,
            code,
            connectPort,
            object : WirelessAdbCommandExecutor.PairCallback {
                override fun onResult(success: Boolean, message: String) {
                    if (success) {
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .remove(KEY_PAIR_HOST)
                            .remove(KEY_PAIR_PORT)
                            .remove(KEY_CONNECT_HOST)
                            .remove(KEY_CONNECT_PORT)
                            .apply()
                        sendBroadcast(Intent(ACTION_STATUS_CHANGED).setPackage(packageName))
                        publishSuccess(message)
                        stopDiscoveryOnly()
                        stopForegroundCompat()
                        stopSelf()
                    } else {
                        notifyCodeInputFromPending(message)
                    }
                }
            }
        )
    }

    private fun notifyCodeInputFromPending(error: String? = null) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val host = prefs.getString(KEY_PAIR_HOST, null).orEmpty()
        val pairPort = prefs.getInt(KEY_PAIR_PORT, 0)
        val connectHost = prefs.getString(KEY_CONNECT_HOST, host).orEmpty()
        val connectPort = prefs.getInt(KEY_CONNECT_PORT, 0)
        if (host.isBlank() || pairPort <= 0 || connectPort <= 0) {
            getSystemService(NotificationManager::class.java).notify(
                NOTIFICATION_ID,
                waitingCodeNotification(error)
            )
            return
        }
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            codeInputNotification(host, pairPort, connectHost, connectPort, error)
        )
    }

    private fun stopPairing() {
        stopDiscoveryOnly()
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .remove(KEY_PAIR_HOST)
            .remove(KEY_PAIR_PORT)
            .remove(KEY_CONNECT_HOST)
            .remove(KEY_CONNECT_PORT)
            .apply()
        stopForegroundCompat()
        stopSelf()
    }

    private fun stopDiscoveryOnly() {
        mdns?.close()
        mdns = null
        lastEndpointKey = null
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE)
        else stopForeground(true)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "无线 ADB 配对",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                setShowBadge(false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) setAllowBubbles(false)
            }
        )
    }

    private fun builder(): Notification.Builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(this, CHANNEL_ID)
    } else {
        Notification.Builder(this)
    }

    private fun searchingNotification(): Notification = builder()
        .setSmallIcon(R.drawable.ic_app)
        .setContentTitle("日志助手正在搜索无线调试")
        .setContentText("打开系统的“使用配对码配对设备”，配对码会在本通知中输入")
        .setOngoing(true)
        .addAction(stopAction())
        .build()

    private fun codeInputNotification(
        pair: com.flyfishxu.kadb.mdns.MdnsEndpoint,
        connect: com.flyfishxu.kadb.mdns.MdnsEndpoint,
        error: String? = null
    ): Notification = codeInputNotification(pair.host, pair.port, connect.host, connect.port, error)

    private fun codeInputNotification(
        pairHost: String,
        pairPort: Int,
        connectHost: String,
        connectPort: Int,
        error: String? = null
    ): Notification {
        val remoteInput = RemoteInput.Builder(REMOTE_INPUT_KEY)
            .setLabel("输入 6 位无线调试配对码")
            .build()
        val replyIntent = Intent(this, WirelessAdbPairingService::class.java)
            .setAction(ACTION_REPLY)
            .setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, REPLY_REQUEST_ID, replyIntent, flags)
        } else {
            PendingIntent.getService(this, REPLY_REQUEST_ID, replyIntent, flags)
        }
        val title = if (error.isNullOrBlank()) "发现无线调试，请输入配对码" else "配对失败，请重新输入配对码"
        val detail = if (error.isNullOrBlank()) {
            "已发现 $pairHost:$pairPort，连接端口 $connectPort"
        } else {
            error
        }
        return builder()
            .setSmallIcon(R.drawable.ic_app)
            .setContentTitle(title)
            .setContentText(detail)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "输入配对码",
                    pending
                ).addRemoteInput(remoteInput).build()
            )
            .addAction(endpointInputAction())
            .addAction(stopAction())
            .build()
    }

    private fun workingNotification(): Notification = builder()
        .setSmallIcon(R.drawable.ic_app)
        .setContentTitle("日志助手正在完成无线 ADB 配对")
        .setContentText("正在连接本机 adbd，请稍候")
        .setOngoing(true)
        .build()

    private fun publishSuccess(message: String) {
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            builder()
                .setSmallIcon(R.drawable.ic_app)
                .setContentTitle("无线 ADB 已连接")
                .setContentText(message)
                .setAutoCancel(true)
                .build()
        )
    }

    private fun publishFailure(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, waitingCodeNotification(message))
    }

    private fun waitingCodeNotification(error: String? = null): Notification {
        val remoteInput = RemoteInput.Builder(REMOTE_INPUT_KEY)
            .setLabel("输入 6 位无线调试配对码")
            .build()
        val replyIntent = Intent(this, WirelessAdbPairingService::class.java)
            .setAction(ACTION_REPLY)
            .setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, REPLY_REQUEST_ID, replyIntent, flags)
        } else {
            PendingIntent.getService(this, REPLY_REQUEST_ID, replyIntent, flags)
        }
        return builder()
            .setSmallIcon(R.drawable.ic_app)
            .setContentTitle("无线调试等待中")
            .setContentText(error ?: "正在搜索端点，可先输入 6 位配对码")
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(null, "输入配对码", pending)
                    .addRemoteInput(remoteInput)
                    .build()
            )
            .addAction(endpointInputAction())
            .addAction(stopAction())
            .build()
    }

    private fun endpointInputAction(): Notification.Action {
        val remoteInput = RemoteInput.Builder(REMOTE_INPUT_ENDPOINT_KEY)
            .setLabel("IP:配对端口:连接端口")
            .build()
        val endpointIntent = Intent(this, WirelessAdbPairingService::class.java)
            .setAction(ACTION_REPLY)
            .setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, ENDPOINT_REQUEST_ID, endpointIntent, flags)
        } else {
            PendingIntent.getService(this, ENDPOINT_REQUEST_ID, endpointIntent, flags)
        }
        return Notification.Action.Builder(null, "输入端点", pending)
            .addRemoteInput(remoteInput)
            .build()
    }

    private fun stopAction(): Notification.Action {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pending = PendingIntent.getService(
            this,
            STOP_REQUEST_ID,
            Intent(this, WirelessAdbPairingService::class.java)
                .setAction(ACTION_STOP)
                .setPackage(packageName),
            flags
        )
        return Notification.Action.Builder(null, "停止监听", pending).build()
    }

    override fun onDestroy() {
        stopDiscoveryOnly()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "WirelessAdbPairing"
        private const val CHANNEL_ID = "wireless_adb_pairing"
        private const val NOTIFICATION_ID = 1201
        private const val REPLY_REQUEST_ID = 1202
        private const val STOP_REQUEST_ID = 1203
        private const val ENDPOINT_REQUEST_ID = 1204
        private const val REMOTE_INPUT_KEY = "wireless_adb_pairing_code"
        private const val REMOTE_INPUT_ENDPOINT_KEY = "wireless_adb_endpoint"
        private const val PREFS = "wireless_adb_pairing"
        private const val KEY_PAIR_HOST = "pair_host"
        private const val KEY_PAIR_PORT = "pair_port"
        private const val KEY_CONNECT_HOST = "connect_host"
        private const val KEY_CONNECT_PORT = "connect_port"
        const val ACTION_START = "com.logassistant.app.action.WIRELESS_ADB_PAIR_START"
        const val ACTION_REPLY = "com.logassistant.app.action.WIRELESS_ADB_PAIR_REPLY"
        const val ACTION_STOP = "com.logassistant.app.action.WIRELESS_ADB_PAIR_STOP"
        const val ACTION_STATUS_CHANGED = "com.logassistant.app.action.WIRELESS_ADB_STATUS_CHANGED"

        @JvmStatic
        fun start(context: Context) {
            val intent = Intent(context, WirelessAdbPairingService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
