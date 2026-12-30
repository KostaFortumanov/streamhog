package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.responses.ParentalRatingResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "parental-ratings")
@RequestMapping("/api/parental_ratings")
class ParentalRatingController {

    @GetMapping
    fun findParentalRatings(): List<ParentalRatingResponse> =
        ParentalRating.entries.map { ParentalRatingResponse(value = it, label = it.label, age = it.age) }
}
