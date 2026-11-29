package com.iu.radio_app.model

/**
 * Angemeldete Person. [id] ist die `userId` ihrer Daten in Firestore.
 * Gehört [email] zu einer Moderation des Senders, ist [hostId] deren ID, sonst `null` (Hörer:in).
 */
data class User(
    val id: String,
    val email: String,
    val hostId: String? = null,
) {
    val isHost: Boolean get() = hostId != null

    companion object {
        /** Moderation, wenn [email] zu einer der [hosts] gehört, sonst Hörer:in (ADR 011). */
        fun of(
            id: String,
            email: String,
            hosts: List<Host>,
        ): User = User(id, email, hosts.find { it.email.equals(email, ignoreCase = true) }?.id)
    }
}
