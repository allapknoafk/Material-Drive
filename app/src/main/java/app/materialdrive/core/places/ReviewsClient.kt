package app.materialdrive.core.places

import app.materialdrive.core.nav.RouteFailure
import java.time.Instant

data class Review(val stars: Int?, val text: String?, val date: Instant?)

data class ReviewSummary(val average: Double?, val count: Int, val reviews: List<Review>)

sealed interface ReviewsResult {
    data class Ok(val summary: ReviewSummary) : ReviewsResult
    data class Failure(val reason: RouteFailure) : ReviewsResult
}

interface ReviewsClient {
    suspend fun reviews(place: NearbyPlace): ReviewsResult
}
