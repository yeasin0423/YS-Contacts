package com.ys.contacts.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.ys.contacts.core.ContactActions

/**
 * Returns a "call this number" action that mirrors AOSP Contacts: ACTION_CALL
 * so the system dialer places the call and asks which SIM to use when the
 * phone has several and no default. CALL_PHONE is requested the first time it
 * is needed; if it is declined the dialer opens with the number prefilled.
 */
@Composable
fun rememberCallAction(): (String) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val number = pending
        pending = null
        if (number != null) {
            if (granted) ContactActions.call(context, number) else ContactActions.dial(context, number)
        }
    }
    return { number ->
        if (number.isNotBlank()) {
            val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                PackageManager.PERMISSION_GRANTED
            if (allowed) {
                ContactActions.call(context, number)
            } else {
                pending = number
                launcher.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }
}
