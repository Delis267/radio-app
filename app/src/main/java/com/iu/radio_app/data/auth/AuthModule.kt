package com.iu.radio_app.data.auth

import com.iu.radio_app.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider

/**
 * Legt fest, welche Implementierung hinter [AuthRepository] steckt (ADR 003).
 * Standard ist Firebase Auth, mit `radio.stubs=true` der Stub. [Provider] erzeugt nur die gewählte.
 */
@Module
@InstallIn(SingletonComponent::class)
object AuthModule {
    @Provides
    fun provideAuthRepository(
        stub: Provider<StubAuthRepository>,
        firebase: Provider<FirebaseAuthRepository>,
    ): AuthRepository = if (BuildConfig.USE_STUBS) stub.get() else firebase.get()
}
