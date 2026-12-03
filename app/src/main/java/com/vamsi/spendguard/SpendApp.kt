package com.vamsi.spendguard

import android.app.Application
import com.vamsi.spendguard.data.Store

class SpendApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}
