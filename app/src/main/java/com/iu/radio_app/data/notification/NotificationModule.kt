package com.iu.radio_app.data.notification

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Legt fest, welche Implementierungen hinter der Einstellung und dem Out-Port für Benachrichtigungen stecken (ADR 003). */
@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationModule {
    @Binds
    abstract fun bindNotificationSettingsRepository(impl: StubNotificationSettingsRepository): NotificationSettingsRepository

    @Binds
    abstract fun bindUpNextNotifier(impl: SystemUpNextNotifier): UpNextNotifier
}
