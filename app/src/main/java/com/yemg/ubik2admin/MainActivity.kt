package com.yemg.ubik2admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yemg.ubik2admin.feature.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val c = (application as UbikApp).container
        setContent { androidx.compose.material3.MaterialTheme { com.yemg.ubik2admin.local.CatalogAdminScreen() } }
    }
}
