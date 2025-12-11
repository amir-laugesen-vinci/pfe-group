package be.vinci.pfe

import android.app.Application

class PfeApplication : Application() {
    // Le conteneur est maintenant accessible via (applicationContext as PfeApplication).appContainer
    lateinit var appContainer: AppContainer

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}