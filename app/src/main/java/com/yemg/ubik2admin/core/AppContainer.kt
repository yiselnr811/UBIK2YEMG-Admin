package com.yemg.ubik2admin.core

import android.app.Application
import androidx.room.Room
import com.yemg.ubik2admin.core.database.AppDatabase
import com.yemg.ubik2admin.core.datastore.Prefs
import com.yemg.ubik2admin.core.network.ConnectivityObserver
import com.yemg.ubik2admin.core.network.NetworkModule
import com.yemg.ubik2admin.core.network.SessionManager
import com.yemg.ubik2admin.core.security.TokenStore
import com.yemg.ubik2admin.core.sync.SyncManager
import com.yemg.ubik2admin.data.Repository

/** Inyección manual: el proyecto es pequeño y no justifica Hilt. */
class AppContainer(app: Application) {
    val session = SessionManager(TokenStore(app))
    private val api = NetworkModule.create(session)
    val db = Room.databaseBuilder(app, AppDatabase::class.java, "ubik_cache.db").build()
    val prefs = Prefs(app)
    val connectivity = ConnectivityObserver(app)
    val sync = SyncManager(app, api, db.dao()) { session.token != null }
    val repo = Repository(api, db.dao(), sync, prefs, session)
}
