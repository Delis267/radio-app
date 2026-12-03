package com.iu.radio_app.usecase

import com.iu.radio_app.data.auth.AuthModule
import com.iu.radio_app.data.auth.AuthRepository
import com.iu.radio_app.data.auth.StubAuthRepository
import com.iu.radio_app.data.radio.RadioModule
import com.iu.radio_app.data.radio.RadioRepository
import com.iu.radio_app.data.radio.stoppedStation
import com.iu.radio_app.data.rating.RatingModule
import com.iu.radio_app.data.rating.RatingRepository
import com.iu.radio_app.data.rating.StubRatingRepository
import com.iu.radio_app.data.songrequest.SongRequestModule
import com.iu.radio_app.data.songrequest.SongRequestRepository
import com.iu.radio_app.data.songrequest.StubSongRequestRepository
import com.iu.radio_app.data.summary.InMemoryModerationSummaryRepository
import com.iu.radio_app.data.summary.ModerationSummaryRepository
import com.iu.radio_app.data.summary.StubSummaryGenerator
import com.iu.radio_app.data.summary.SummaryGenerator
import com.iu.radio_app.data.summary.SummaryModule
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * Use-Case-Tests laufen immer gegen die Stubs, egal wie `radio.stubs` steht. Firebase erreichen sie nie.
 * Der Sender steht still: Es läuft durchgehend der erste Titel der Sendung mit Elise.
 */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [AuthModule::class, RadioModule::class, RatingModule::class, SongRequestModule::class, SummaryModule::class],
)
abstract class StubDataModule {
    @Binds
    abstract fun bindAuthRepository(impl: StubAuthRepository): AuthRepository

    @Binds
    abstract fun bindRatingRepository(impl: StubRatingRepository): RatingRepository

    @Binds
    abstract fun bindSongRequestRepository(impl: StubSongRequestRepository): SongRequestRepository

    @Binds
    abstract fun bindModerationSummaryRepository(impl: InMemoryModerationSummaryRepository): ModerationSummaryRepository

    @Binds
    abstract fun bindSummaryGenerator(impl: StubSummaryGenerator): SummaryGenerator

    companion object {
        @Provides
        @Singleton
        fun provideRadioRepository(): RadioRepository = stoppedStation()
    }
}
