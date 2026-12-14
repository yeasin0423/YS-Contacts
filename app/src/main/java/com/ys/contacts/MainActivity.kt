package com.ys.contacts

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ys.contacts.core.IntentRouter
import com.ys.contacts.ui.AppNavViewModel
import com.ys.contacts.ui.AppRoot
import com.ys.contacts.ui.ContactsViewModel

class MainActivity : ComponentActivity() {
    private val vm: ContactsViewModel by viewModels()
    private val nav: AppNavViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent { AppRoot(vm, nav) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val parsed = IntentRouter.parse(intent)
        nav.resultRequested = parsed.expectsResult
        parsed.route?.let { nav.start(it) }
    }

    fun finishPicker(intent: Intent?) {
        if (intent != null) setResult(RESULT_OK, intent) else setResult(RESULT_CANCELED)
        finish()
    }
}
