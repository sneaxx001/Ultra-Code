package com.ultracode.app

import android.app.Application
import com.ultracode.app.core.ErrorLog
import com.ultracode.app.core.Settings
import com.ultracode.app.core.Ubuntu

class UltraCodeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ErrorLog.init(this)
        Settings.init(this)
        Ubuntu.init(this)
    }
}
