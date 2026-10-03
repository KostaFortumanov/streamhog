package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "user_library_order")
data class UserLibraryOrder(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "user_id")
    val userId: Long,

    @Column(name = "library_id")
    val libraryId: Long,

    @Column(name = "sort")
    val sort: Int,
)
