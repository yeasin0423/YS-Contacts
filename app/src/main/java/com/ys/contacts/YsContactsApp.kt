package com.ys.contacts

import android.app.Application
import com.ys.contacts.data.ContactsRepository
import com.ys.contacts.data.SettingsRepository

class YsContactsApp : Application() {
    lateinit var settings: SettingsRepository
        private set
    lateinit var repository: ContactsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
        repository = ContactsRepository(this)
    }
}

val android.content.Context.ysApp: YsContactsApp
    get() = applicationContext as YsContactsApp
