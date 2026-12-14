# UML

## Domänenmodell

```mermaid
classDiagram
    class Track {
        id: String
        title: String
        artist: String
        album: String?
        releaseYear: Int?
        coverUrl: String?
    }
    class PlayedTrack {
        track: Track
        startedAt: Instant
    }
    class SongRequest {
        id: String
        track: Track
        requestedAt: Instant
        status: Status
        isFulfilledBy(played: PlayedTrack) Boolean
        markedPlayed() SongRequest
    }
    class Status {
        <<enumeration>>
        OPEN
        PLAYED
    }
    class RequestedTrack {
        track: Track
        requestCount: Int
        lastRequestedAt: Instant
    }
    class SongSuggestion {
        id: String
        text: String
        createdAt: Instant
    }
    class Show {
        id: String
        title: String
        host: Host
        startsAt: Instant
        endsAt: Instant
    }
    class Host {
        id: String
        name: String
        description: String
        photoUrl: String?
        email: String
    }
    class User {
        id: String
        email: String
        hostId: String?
        /isHost: Boolean
        of(id, email, hosts) User$
    }
    class Rating {
        target: RatingTarget
        email: String?
        stars: Int
        comment: String?
        createdAt: Instant
    }
    class RatingTarget {
        <<sealed>>
    }
    class Song { trackId: String }
    class ShowTarget["Show"] { showId: String }
    class Moderation { hostId: String }
    class RatingSummary {
        countByStars: Map~Int, Int~
        /count: Int
        /average: Double?
    }
    class ModerationSummary {
        text: String
        newestCommentAt: Instant
    }

    PlayedTrack --> "1" Track
    SongRequest --> "1" Track
    SongRequest --> Status
    RequestedTrack --> "1" Track
    Show --> "1" Host
    SongRequest ..> PlayedTrack : isFulfilledBy
    User ..> Host : hostId
    Rating --> "1" RatingTarget
    RatingTarget <|.. Song
    RatingTarget <|.. ShowTarget
    RatingTarget <|.. Moderation
    RatingSummary ..> Rating : fasst zusammen
    ModerationSummary ..> Rating : fasst Kommentare zusammen
```
