package com.example.consenzy

import android.app.Application
import com.example.consenzy.demo.DemoBackend
import com.example.consenzy.session.AppMode
import com.example.consenzy.session.SessionBackend
import com.example.consenzy.session.SessionServerBackend

/** Holds the backends for the life of the process, so demo data survives sign-out and screen changes. */
class ExampleApplication : Application() {
    /** In-app demo: synthetic data, no network. */
    val demoBackend: DemoBackend by lazy { DemoBackend.fromAssets(this) }

    /** Session server, BuildConfig.SESSION_SERVER_URL by default (gradle property consenzySessionServerUrl). */
    private var sessionServer: Pair<String, SessionServerBackend>? = null

    /** The session server client for [url], kept while the URL stays the same (Developer settings can change it). */
    fun sessionServerBackend(url: String): SessionServerBackend {
        sessionServer?.let { (current, backend) -> if (current == url) return backend }
        return SessionServerBackend(url).also { sessionServer = url to it }
    }

    fun backend(mode: AppMode, sessionServerUrl: String = BuildConfig.SESSION_SERVER_URL): SessionBackend = when (mode) {
        AppMode.IN_APP_DEMO -> demoBackend
        AppMode.SESSION_SERVER -> sessionServerBackend(sessionServerUrl)
    }
}
