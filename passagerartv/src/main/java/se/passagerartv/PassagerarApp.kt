package se.passagerartv

import android.app.Application

class PassagerarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PlayerHub.init(this)
    }
}
