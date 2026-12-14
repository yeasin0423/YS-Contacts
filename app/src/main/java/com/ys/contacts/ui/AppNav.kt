package com.ys.contacts.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.ys.contacts.core.InsertExtras
import com.ys.contacts.core.PickerMode
import com.ys.contacts.ui.screens.HomeTab

/** Every destination in the app. Kept in a ViewModel so rotation never loses the stack. */
sealed interface Route {
    data class Home(val tab: HomeTab = HomeTab.Contacts) : Route
    data class Detail(val contactId: Long) : Route
    data class DetailByLookup(val lookupKey: String) : Route
    data class Edit(val contactId: Long? = null, val rawContactId: Long? = null, val extras: InsertExtras? = null) : Route
    data class Search(val initialQuery: String? = null) : Route
    data object Settings : Route
    data class Group(val groupId: Long) : Route
    data class Picker(val mode: PickerMode, val arg: String? = null) : Route
    data class ImportVCard(val uris: List<Uri> = emptyList(), val text: String? = null) : Route
    data object SimImport : Route
    data class ShowOrCreate(val value: String, val isEmail: Boolean) : Route
    data class OpenRaw(val rawContactId: Long) : Route
}

class AppNavViewModel : ViewModel() {
    val stack = mutableStateListOf<Route>(Route.Home())
    var resultRequested by mutableStateOf(false)

    /** A fresh launch intent replaces whatever was on screen. */
    fun start(route: Route) {
        stack.clear()
        if (route is Route.Home) {
            stack.add(route)
        } else {
            stack.add(Route.Home())
            stack.add(route)
        }
    }

    fun push(route: Route) {
        if (stack.isEmpty()) stack.add(Route.Home())
        stack.add(route)
    }

    fun pop(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun replaceTop(route: Route) {
        if (stack.isEmpty()) stack.add(route) else stack[stack.lastIndex] = route
    }

    fun setHomeTab(tab: HomeTab) {
        if (stack.isNotEmpty() && stack[0] is Route.Home) stack[0] = Route.Home(tab)
        else stack.add(0, Route.Home(tab))
    }
}
