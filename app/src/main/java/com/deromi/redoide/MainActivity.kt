package com.deromi.redoide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.deromi.redoide.billing.BillingManager
import com.deromi.redoide.console.ConsoleEngine
import com.deromi.redoide.data.IdeRepository
import com.deromi.redoide.ui.IdeScreen
import com.deromi.redoide.ui.theme.RedoIdeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = IdeRepository(applicationContext)
        val consoleEngine = ConsoleEngine(applicationContext)
        val billingManager = BillingManager(applicationContext)

        setContent {
            RedoIdeTheme {
                IdeScreen(
                    repository = repository,
                    consoleEngine = consoleEngine,
                    billingManager = billingManager
                )
            }
        }
    }
}
