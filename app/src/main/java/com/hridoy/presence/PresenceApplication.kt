package com.hridoy.presence

import android.app.Application
import com.hridoy.presence.data.local.PresenceDatabase

class PresenceApplication : Application() {
    val database by lazy { PresenceDatabase.get(this) }
}
