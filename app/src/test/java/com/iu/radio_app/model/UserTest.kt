package com.iu.radio_app.model

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.Test

/** Rolle aus der E-Mail (ADR 011). */
class UserTest {
    private val elise = Host("elise-mueller", "Elise Müller", "", photoUrl = null, email = "elise@radio-app.test")
    private val tom = Host("tom-berger", "Tom Berger", "", photoUrl = null, email = "tom@radio-app.test")
    private val hosts = listOf(elise, tom)

    @Test
    fun `E-Mail einer Moderation ergibt deren hostId`() {
        val user = User.of("uid1", "tom@radio-app.test", hosts)

        assertThat(user.hostId).isEqualTo("tom-berger")
        assertThat(user.isHost).isTrue()
    }

    @Test
    fun `Gross- und Kleinschreibung der E-Mail spielt keine Rolle`() {
        assertThat(User.of("uid1", "ELISE@radio-app.test", hosts).hostId).isEqualTo("elise-mueller")
    }

    @Test
    fun `andere E-Mail ist Hoerer oder Hoererin`() {
        val user = User.of("uid2", "hoerer1@radio-app.test", hosts)

        assertThat(user.hostId).isNull()
        assertThat(user.isHost).isFalse()
        assertThat(user.id).isEqualTo("uid2")
    }
}
