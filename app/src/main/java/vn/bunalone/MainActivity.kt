package vn.bunalone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    private val vm: AppVm by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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