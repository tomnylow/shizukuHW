package com.example.shizukuhw

import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.rikka.shizuku.Shizuku
import dev.rikka.shizuku.ShizukuRemoteProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

class MainViewModel : ViewModel() {

    private val _shizukuRunning = MutableStateFlow(false)
    val shizukuRunning: StateFlow<Boolean> = _shizukuRunning.asStateFlow()

    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _serviceUid = MutableStateFlow<Int?>(null)
    val serviceUid: StateFlow<Int?> = _serviceUid.asStateFlow()

    private val _animScales = MutableStateFlow<Map<String, String>>(emptyMap())
    val animScales: StateFlow<Map<String, String>> = _animScales.asStateFlow()

    // Слушатели
    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        _shizukuRunning.value = true
        checkPermission()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _shizukuRunning.value = false
        _permissionGranted.value = false
        _serviceUid.value = null
        _animScales.value = emptyMap()
    }

    private val requestPermissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        _permissionGranted.value = grantResult == PackageManager.PERMISSION_GRANTED
        if (_permissionGranted.value) {
            fetchServiceUid()
            refreshAnimScales()
        }
    }

    init {
        Shizuku.addBinderReceivedListener(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(requestPermissionListener)

        _shizukuRunning.value = Shizuku.pingBinder()
        if (_shizukuRunning.value) checkPermission()
    }

    private fun checkPermission() {
        try {
            val granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            _permissionGranted.value = granted
            if (granted) {
                fetchServiceUid()
                refreshAnimScales()
            }
        } catch (e: Exception) {
            _permissionGranted.value = false
        }
    }

    private fun fetchServiceUid() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val uid = Shizuku.getUid()
                _serviceUid.value = uid
            } catch (e: Exception) {
                val uidStr = runCommand("id -u")
                _serviceUid.value = uidStr.toIntOrNull()
            }
        }
    }

    fun requestPermission() {
        if (Shizuku.pingBinder()) {
            if (Shizuku.isPreV11()) return
            Shizuku.requestPermission(100)
        }
    }

    private fun runCommand(cmd: String): String {
        // Важно: используем dev.rikka.shizuku.Shizuku.newProcess
        val process: ShizukuRemoteProcess = Shizuku.newProcess(
            arrayOf("sh", "-c", cmd),
            null,
            null
        )

        val outReader = BufferedReader(InputStreamReader(process.inputStream))
        val errReader = BufferedReader(InputStreamReader(process.errorStream))
        val out = StringBuilder()
        val err = StringBuilder()

        var line: String?
        while (outReader.readLine().also { line = it } != null) {
            out.append(line).append("\n")
        }
        while (errReader.readLine().also { line = it } != null) {
            err.append(line).append("\n")
        }

        process.waitFor()

        if (err.isNotEmpty()) {
            throw RuntimeException("Shell error: ${err.toString().trim()}")
        }
        return out.toString().trim()
    }

    fun setAnimations(enabled: Boolean) {
        if (!_permissionGranted.value) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val value = if (enabled) "1" else "0"
                runCommand("settings put global window_animation_scale $value")
                runCommand("settings put global transition_animation_scale $value")
                runCommand("settings put global animator_duration_scale $value")
                refreshAnimScales()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun refreshAnimScales() {
        if (!_permissionGranted.value) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val window = runCommand("settings get global window_animation_scale")
                val transition = runCommand("settings get global transition_animation_scale")
                val animator = runCommand("settings get global animator_duration_scale")
                _animScales.value = mapOf(
                    "window_animation_scale" to window,
                    "transition_animation_scale" to transition,
                    "animator_duration_scale" to animator
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(requestPermissionListener)
    }
}