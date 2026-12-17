package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*
import org.hibernate.annotations.Immutable

@Entity
@Immutable
@Table(name = "v_video_media_item_infos")
data class VideoMediaItemInfoView(
    @Id
    val id: Long,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: MediaItemType,

    @Column(name = "duration_ms")
    val durationMillis: Long,

    @Column(name = "title")
    val title: String,

    @Column(name = "overview")
    val overview: String?,

    @Column(name = "backdrop_id")
    val backdropId: Long?,

    @Column(name = "movie_id")
    val movieId: Long?,

    @Column(name = "tv_show_id")
    val tvShowId: Long?,

    @Column(name = "tv_show_title")
    val tvShowTitle: String?,

    @Column(name = "season_number")
    val seasonNumber: Int?,

    @Column(name = "episode_number")
    val episodeNumber: Int?,

    @Column(name = "episode_end_number")
    val episodeEndNumber: Int?,
) {

    fun <T> withEpisodeIds(block: (tvShowId: Long, season: Int, episode: Int) -> T): T? {
        val tvShow = tvShowId
        val season = seasonNumber
        val episode = episodeNumber
        return if (tvShow != null && season != null && episode != null) {
            block(tvShow, season, episode)
        } else {
            null
        }
    }
}
