package com.gptvikgpt.dexpremote

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import java.util.concurrent.Executor

/** Standard Bluetooth HID keyboard transport. This does not emulate a proprietary BLE voice remote. */
class BluetoothHidRemote(private val context: Context) {
    companion object {
        private const val REPORT_ID = 1
        private val DESCRIPTOR = byteArrayOf(
            0x05,0x01,0x09,0x06,0xA1.toByte(),0x01,0x85.toByte(),0x01,
            0x05,0x07,0x19,0xE0.toByte(),0x29,0xE7.toByte(),0x15,0x00,0x25,0x01,
            0x75,0x01,0x95.toByte(),0x08,0x81.toByte(),0x02,
            0x95.toByte(),0x01,0x75,0x08,0x81.toByte(),0x01,
            0x95.toByte(),0x05,0x75,0x01,0x05,0x08,0x19,0x01,0x29,0x05,
            0x91.toByte(),0x02,0x95.toByte(),0x01,0x75,0x03,0x91.toByte(),0x01,
            0x95.toByte(),0x06,0x75,0x08,0x15,0x00,0x25,0x65,0x05,0x07,
            0x19,0x00,0x29,0x65,0x81.toByte(),0x00,0xC0.toByte()
        )
    }

    private val adapter = BluetoothAdapter.getDefaultAdapter()
    private var hid: BluetoothHidDevice? = null
    var state = "Bluetooth HID не запущен"
        private set
    var devices: List<BluetoothDevice> = emptyList()
        private set
    var onChanged: ((String, List<BluetoothDevice>) -> Unit)? = null

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(device: BluetoothDevice?, plugged: Boolean) {
            state = if (plugged) "HID-пульт зарегистрирован. Выбери телевизор в списке." else "Регистрация HID отключена"
            refresh()
        }
        override fun onConnectionStateChanged(device: BluetoothDevice?, newState: Int) {
            state = when (newState) {
                BluetoothProfile.STATE_CONNECTED -> "Bluetooth HID подключён"
                BluetoothProfile.STATE_CONNECTING -> "Подключение…"
                else -> "Bluetooth HID не подключён"
            }
            refresh()
        }
    }

    fun start() {
        if (adapter == null) { state = "Bluetooth отсутствует"; refresh(); return }
        try {
            if (Build.VERSION.SDK_INT >= 31 &&
                context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                state = "Нужно разрешение «Устройства поблизости»"; refresh(); return
            }
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    if (profile != BluetoothProfile.HID_DEVICE) return
                    hid = proxy as BluetoothHidDevice
                    val sdp = BluetoothHidDeviceAppSdpSettings("DEXP Green Remote", "TV remote", "DEXP", BluetoothHidDevice.SUBCLASS1_KEYBOARD, DESCRIPTOR)
                    val ok = hid?.registerApp(sdp, null, null, Executor { it.run() }, callback) ?: false
                    state = if (ok) "Регистрация Bluetooth HID…" else "Не удалось зарегистрировать HID"
                    refreshDevices()
                }
                override fun onServiceDisconnected(profile: Int) { hid = null; state = "Bluetooth HID отключён"; refresh() }
            }, BluetoothProfile.HID_DEVICE)
        } catch (e: Exception) { state = "Bluetooth HID недоступен: ${e.message}"; refresh() }
    }

    fun refreshDevices() {
        try { devices = adapter?.bondedDevices?.toList().orEmpty() }
        catch (_: Exception) { state = "Нет доступа к Bluetooth-устройствам" }
        refresh()
    }

    fun connect(device: BluetoothDevice) {
        try {
            val ok = hid?.connect(device) ?: false
            state = if (ok) "Запрос подключения отправлен: ${device.name ?: device.address}" else "Телевизор не принял HID-подключение"
        } catch (e: Exception) { state = "Ошибка подключения: ${e.message}" }
        refresh()
    }

    fun key(usage: Int) {
        val device = try { devices.firstOrNull { hid?.getConnectionState(it) == BluetoothProfile.STATE_CONNECTED } } catch (_: Exception) { null }
        if (device == null || hid == null) { state = "Сначала подключи телевизор"; refresh(); return }
        try {
            hid?.sendReport(device, REPORT_ID, byteArrayOf(0,0,usage.toByte(),0,0,0,0))
            hid?.sendReport(device, REPORT_ID, byteArrayOf(0,0,0,0,0,0,0))
        } catch (e: Exception) { state = "Ошибка отправки: ${e.message}"; refresh() }
    }

    private fun refresh() { onChanged?.invoke(state, devices) }
}
