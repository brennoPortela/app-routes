package com.xateenergia.vendedoresminum.di

import android.content.Context
import com.xateenergia.vendedoresminum.domain.session.LocalDeviceSession
import com.xateenergia.vendedoresminum.domain.session.SessionProvider
import com.xateenergia.vendedoresminum.domain.session.SessionStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.UUID
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SessionModule {
    @Provides
    @Singleton
    fun provideSessionProvider(@ApplicationContext context: Context): SessionProvider {
        val preferences = context.getSharedPreferences("session", Context.MODE_PRIVATE)
        val store = object : SessionStore {
            override fun read(key: String): String? = preferences.getString(key, null)
            override fun write(key: String, value: String) {
                preferences.edit().putString(key, value).apply()
            }
        }
        return LocalDeviceSession(store) { UUID.randomUUID().toString() }
    }
}
