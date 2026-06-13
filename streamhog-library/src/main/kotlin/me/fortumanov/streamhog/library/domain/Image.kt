package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "images")
data class Image(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "path")
    val path: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: ImageType,

    @Column(name = "width")
    val width: Int,

    @Column(name = "height")
    val height: Int,
) {

    fun tag(): String = hashCode().toUInt().toString(36)
}
