package com.example.shizukuhw

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.shizukuhw.ui.theme.ShizukuHWTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ShizukuHWTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val shizukuRunning by viewModel.shizukuRunning.collectAsState()
    val permissionGranted by viewModel.permissionGranted.collectAsState()
    val serviceUid by viewModel.serviceUid.collectAsState()
    val animScales by viewModel.animScales.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        StatusRow("Статус Shizuku", if (shizukuRunning) "Запущен" else "Не запущен")
        StatusRow("Разрешение", if (permissionGranted) "Выдано" else "Не выдано")
        StatusRow("UID сервиса", serviceUid?.toString() ?: "Не определён")

        Spacer(modifier = Modifier.height(16.dp))
        Text("Текущие значения анимации:", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 16.sp)
        animScales.forEach { (key, value) ->
            Text("$key: $value")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = { viewModel.requestPermission() }, modifier = Modifier.fillMaxWidth()) {
            Text("Запросить разрешение")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { viewModel.setAnimations(false) }, modifier = Modifier.fillMaxWidth()) {
            Text("Выключить анимации")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { viewModel.setAnimations(true) }, modifier = Modifier.fillMaxWidth()) {
            Text("Восстановить анимации")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { viewModel.refreshAnimScales() }, modifier = Modifier.fillMaxWidth()) {
            Text("Проверить текущие значения")
        }
    }
}

@Composable
fun StatusRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text("$label: ", fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        Text(value)
    }
}