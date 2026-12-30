package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.MetadataField
import me.fortumanov.streamhog.library.domain.MetadataUpdate
import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.domain.TvShowStatus
import me.fortumanov.streamhog.library.service.MetadataFixtures.season
import me.fortumanov.streamhog.library.service.MetadataFixtures.tvShow
import org.mockito.Mockito.*
import java.time.LocalDate

class MetadataEditServiceTest : FunSpec({

    fun update(
        title: String = "The Wire",
        sortTitle: String? = null,
        lockedFields: Set<MetadataField> = setOf(MetadataField.TITLE),
        episodeOrder: EpisodeOrder? = null,
        status: TvShowStatus? = null,
    ) = MetadataUpdate(
        title = title,
        sortTitle = sortTitle,
        originalTitle = " ",
        overview = "Overview",
        parentalRating = ParentalRating.TV_MA,
        releaseDate = LocalDate.of(2002, 6, 2),
        status = status,
        lockedFields = lockedFields,
        episodeOrder = episodeOrder,
    )

    test("should update tv show and recompute sort title") {
        val tvShowService = mock<TvShowService>()
        val service = MetadataEditService(mock(), tvShowService, NameParser())
        val tvShow = tvShow()

        service.updateTvShow(
            tvShow,
            update(sortTitle = "Ignored", episodeOrder = EpisodeOrder.DVD, status = TvShowStatus.ENDED),
        )

        verify(tvShowService).saveTvShow(
            tvShow.copy(
                title = "The Wire",
                sortTitle = "wire",
                originalTitle = null,
                overview = "Overview",
                parentalRating = ParentalRating.TV_MA,
                releaseDate = LocalDate.of(2002, 6, 2),
                status = TvShowStatus.ENDED,
                lockedFields = setOf(MetadataField.TITLE),
                episodeOrder = EpisodeOrder.DVD,
            )
        )
    }

    test("should keep locked sort title") {
        val tvShowService = mock<TvShowService>()
        val service = MetadataEditService(mock(), tvShowService, NameParser())
        val tvShow = tvShow()
        val locked = setOf(MetadataField.TITLE, MetadataField.SORT_TITLE)

        service.updateTvShow(tvShow, update(sortTitle = "Wire, The", lockedFields = locked))

        verify(tvShowService).saveTvShow(
            tvShow.copy(
                title = "The Wire",
                sortTitle = "Wire, The",
                originalTitle = null,
                overview = "Overview",
                parentalRating = ParentalRating.TV_MA,
                releaseDate = LocalDate.of(2002, 6, 2),
                lockedFields = locked,
            )
        )
    }

    test("should ignore fields seasons do not support") {
        val tvShowService = mock<TvShowService>()
        val service = MetadataEditService(mock(), tvShowService, NameParser())
        val season = season()

        service.updateSeason(
            season,
            update(title = "Pilot season", lockedFields = setOf(MetadataField.TITLE, MetadataField.PARENTAL_RATING)),
        )

        verify(tvShowService).saveSeason(
            season.copy(
                title = "Pilot season",
                overview = "Overview",
                releaseDate = LocalDate.of(2002, 6, 2),
                lockedFields = setOf(MetadataField.TITLE),
            )
        )
    }
})
