package vn.bunalone

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    private val vm: AppVm by viewModels()
    private val askNotifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFFC0392B))) {
                val snack = remember { SnackbarHostState() }
                LaunchedEffect(vm.msg) { vm.msg?.let { snack.showSnackbar(it); vm.msg = null } }
                Scaffold(snackbarHost = { SnackbarHost(snack) }) { pad ->
                    Box(Modifier.padding(pad).fillMaxSize()) {
                        when (vm.user?.role) {
                            null -> AuthScreen(vm)
                            "OWNER" -> OwnerApp(vm)
                            else -> CustomerApp(vm)
                        }
                        if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}