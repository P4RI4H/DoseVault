package com.dosevault.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import com.dosevault.app.ui.DoseVaultApp
import com.dosevault.app.viewmodel.MedicationViewModel
import com.dosevault.app.viewmodel.MedicationViewModelFactory
import com.dosevault.app.ui.theme.MyApplicationTheme
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Manual constructor injection off Application context, robust and compiling instantly
        val repository = (application as DoseVaultApp).repository
        val prefs = com.dosevault.app.data.local.UserPreferencesManager(applicationContext)
        val viewModel: MedicationViewModel by viewModels {
            MedicationViewModelFactory(repository, prefs)
        }

        setContent {
            DoseVaultApp(viewModel = viewModel)
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MyApplicationTheme {
        Greeting("Android")
    }
}
