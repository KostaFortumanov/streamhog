package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "tv_show_keywords")
data class TvShowKeyword(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "tv_show_id")
    val tvShow: TvShow,

    @ManyToOne
    @JoinColumn(name = "keyword_id")
    val keyword: Keyword,
)
