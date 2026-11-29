package com.iu.radio_app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.iu.radio_app.R
import kotlinx.serialization.Serializable

/** Alle Ziele der Navigation. Ein neuer Bildschirm bekommt hier einen Eintrag und in [MainNavigation] ein `entry`. */
@Serializable
sealed interface Destination : NavKey {
    @Serializable
    data object NowPlaying : Destination

    @Serializable
    data object Show : Destination

    @Serializable
    data object HostProfile : Destination

    @Serializable
    data object SongRequest : Destination

    @Serializable
    data object ModeratorLive : Destination

    @Serializable
    data object ModeratorRequests : Destination

    @Serializable
    data object ModeratorShows : Destination

    @Serializable
    data object ModeratorProfile : Destination
}

/** Die Tabs der unteren Navigationsleiste. Welche erscheinen, hängt von der Rolle ab, siehe [listenerTabs] und [moderatorTabs]. */
enum class TopLevelDestination(
    val destination: Destination,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    NOW_PLAYING(Destination.NowPlaying, R.string.nav_now_playing, R.drawable.ic_radio),
    SONG_REQUEST(Destination.SongRequest, R.string.nav_song_request, R.drawable.ic_heart),
    SHOW(Destination.Show, R.string.nav_show, R.drawable.ic_list_music),
    HOST_PROFILE(Destination.HostProfile, R.string.nav_host, R.drawable.ic_mic),
    MODERATOR_LIVE(Destination.ModeratorLive, R.string.nav_moderator_live, R.drawable.ic_radio),
    MODERATOR_REQUESTS(Destination.ModeratorRequests, R.string.nav_moderator_requests, R.drawable.ic_heart),
    MODERATOR_SHOWS(Destination.ModeratorShows, R.string.nav_moderator_shows, R.drawable.ic_list_music),
    MODERATOR_PROFILE(Destination.ModeratorProfile, R.string.nav_moderator_profile, R.drawable.ic_mic),
    ;

    companion object {
        /** Tabs der Hörer:innen in der Reihenfolge des Figma-Designs. */
        val listenerTabs = listOf(NOW_PLAYING, SONG_REQUEST, SHOW, HOST_PROFILE)

        /** Tabs der Moderation in der Reihenfolge der Wireframes. */
        val moderatorTabs = listOf(MODERATOR_LIVE, MODERATOR_REQUESTS, MODERATOR_SHOWS, MODERATOR_PROFILE)
    }
}
