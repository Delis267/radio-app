package com.iu.radio_app.data.songrequest

import com.iu.radio_app.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider

/**
 * Legt fest, welche Implementierung hinter [SongRequestRepository] steckt (ADR 003).
 * Standard ist Firestore, mit `radio.stubs=true` der Stub. [Provider] erzeugt nur die gewählte.
 */
@Module
@InstallIn(SingletonComponent::class)
object SongRequestModule {
    @Provides
    fun provideSongRequestRepository(
        stub: Provider<StubSongRequestRepository>,
        firestore: Provider<FirestoreSongRequestRepository>,
    ): SongRequestRepository = if (BuildConfig.USE_STUBS) stub.get() else firestore.get()
}
