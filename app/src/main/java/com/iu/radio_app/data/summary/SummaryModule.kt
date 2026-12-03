package com.iu.radio_app.data.summary

import com.iu.radio_app.BuildConfig
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider

/**
 * Legt fest, wer Zusammenfassungen erzeugt (ADR 003).
 * Standard ist Gemini über Firebase AI Logic, mit `radio.stubs=true` der Stub. [Provider] erzeugt nur den gewählten.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class SummaryModule {
    @Binds
    abstract fun bindModerationSummaryRepository(impl: InMemoryModerationSummaryRepository): ModerationSummaryRepository

    companion object {
        @Provides
        fun provideSummaryGenerator(
            stub: Provider<StubSummaryGenerator>,
            gemini: Provider<GeminiSummaryGenerator>,
        ): SummaryGenerator = if (BuildConfig.USE_STUBS) stub.get() else gemini.get()
    }
}
