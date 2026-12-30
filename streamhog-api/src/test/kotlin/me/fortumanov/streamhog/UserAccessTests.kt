package me.fortumanov.streamhog

import me.fortumanov.streamhog.library.domain.ParentalRating
import me.fortumanov.streamhog.library.service.LibraryDeletionService
import me.fortumanov.streamhog.library.service.LibraryService
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole
import me.fortumanov.streamhog.security.service.SessionService
import me.fortumanov.streamhog.security.service.UserManagementService
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request
import java.awt.image.BufferedImage
import java.nio.file.Files
import javax.imageio.ImageIO

/**
 * Library 1 has movie 1 (media 1) and library 2 has movie 2 (media 2).
 * Library 3 has tv show 1 (media 3 and 4) and library 4 has tv show 2 (media 5 and 6).
 */
@SpringBootTest(properties = ["spring.datasource.url=jdbc:h2:mem:access;DB_CLOSE_DELAY=-1"])
@AutoConfigureMockMvc
class UserAccessTests {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var jdbc: JdbcTemplate

    @Autowired
    lateinit var users: UserManagementService

    @Autowired
    lateinit var sessions: SessionService

    @Autowired
    lateinit var libraries: LibraryService

    @Autowired
    lateinit var libraryDeletion: LibraryDeletionService

    @BeforeEach
    fun seed() {
        users.findAll().forEach(users::delete)
        listOf("episode_people", "people", "tv_shows", "media_items", "libraries").forEach {
            jdbc.execute("delete from $it")
        }
        (1..4).forEach { id ->
            val type = if (id <= 2) "MOVIES" else "TV_SHOWS"
            jdbc.update(
                "insert into libraries (id, title, slug, type, sort) values (?, ?, ?, ?, ?)",
                id, "Library $id", "library_$id", type, id,
            )
        }
        val libraryByMedia = mapOf(1 to 1, 2 to 2, 3 to 3, 4 to 3, 5 to 4, 6 to 4)
        libraryByMedia.forEach { [media, library] ->
            jdbc.update(
                """insert into media_items
                    (id, path, container, duration_ms, size_bytes, total_bitrate, type, media_type)
                    values (?, ?, 'mkv', 6000000, 1, 1, ?, 'VIDEO')""",
                media, "/missing/$media.mkv", if (library <= 2) "MOVIE" else "EPISODE",
            )
            jdbc.update("insert into media_item_libraries (media_item_id, library_id) values (?, ?)", media, library)
            jdbc.update(
                """insert into media_item_streams
                    (id, media_item_id, index, codec, type, anamorphic, interlaced, is_default, is_forced,
                     hearing_impaired, is_external)
                    values (?, ?, 0, 'hdmv_pgs_subtitle', 'SUBTITLE', false, false, false, false, false, false)""",
                media, media,
            )
        }
        jdbc.execute("insert into people (id, name, has_external_data) values (1, 'Actor', true)")
        (1..2).forEach { id ->
            jdbc.update(
                "insert into movies (id, title, sort_title, media_item_id) values (?, ?, ?, ?)",
                id, "Movie $id", "Movie $id", id,
            )
            jdbc.update(
                "insert into tv_shows (id, title, sort_title, path) values (?, ?, ?, ?)",
                id, "Show $id", "Show $id", "/missing/show$id",
            )
            jdbc.update("insert into seasons (id, title, number, tv_show_id) values (?, 'Season', 1, ?)", id, id)
            (1..2).forEach { number ->
                val media = id * 2 + number
                jdbc.update(
                    "insert into episodes (id, title, number, media_item_id, season_id) values (?, ?, ?, ?, ?)",
                    media, "Episode $media", number, media, id,
                )
                jdbc.update(
                    """insert into episode_people (episode_id, person_id, role, episode_person_type)
                        values (?, 1, 'Role', 'MAIN_CAST')""",
                    media,
                )
            }
        }
    }

    @Test
    fun `lists only accessible libraries and their items`() {
        val token = token(restricted())

        get(token, "/api/library").andExpect {
            status { isOk() }
            jsonPath("$[*].id", containsInAnyOrder(1, 3))
        }
        get(token, "/api/library/featured").andExpect {
            jsonPath("$[*].title", containsInAnyOrder("Movie 1", "Show 1"))
        }
        get(token, "/api/library/recently_added").andExpect {
            jsonPath("$[*].libraryId", containsInAnyOrder(1, 3))
        }
        get(token, "/api/people/1").andExpect {
            status { isOk() }
            jsonPath("$.credits[*].title", containsInAnyOrder("Show 1"))
        }
    }

    @Test
    fun `hides watch history of libraries that are no longer accessible`() {
        val user = restricted()
        val token = token(user)
        listOf(1, 2).forEach {
            jdbc.update(
                """insert into watch_history (media_item_id, user_id, playback_position_millis, continue_watching)
                    values (?, ?, 1000, true)""",
                it, user.id,
            )
        }
        listOf(3, 5).forEach {
            jdbc.update(
                """insert into watch_history (media_item_id, user_id, playback_position_millis, watched)
                    values (?, ?, 0, true)""",
                it, user.id,
            )
        }

        get(token, "/api/video/continue_watching").andExpect {
            status { isOk() }
            jsonPath("$[*].mediaItemId", containsInAnyOrder(1))
        }
        get(token, "/api/video/next_up").andExpect {
            status { isOk() }
            jsonPath("$[*].mediaItemId", containsInAnyOrder(4))
        }
    }

    @Test
    fun `doesn't find media of other libraries`() {
        val token = token(restricted())

        listOf(
            "/api/library/library_1/items",
            "/api/library/library_1/filters",
            "/api/media/1/details",
            "/api/media/tv/1",
            "/api/media/tv/1/seasons",
            "/api/media/tv/1/season/1",
            "/api/people/1/tv/1",
            "/api/video/1",
        ).forEach { url -> get(token, url).andExpect { status { isOk() } } }

        listOf(
            "/api/library/library_2/items",
            "/api/library/library_2/filters",
            "/api/media/2/details",
            "/api/media/tv/2",
            "/api/media/tv/2/seasons",
            "/api/media/tv/2/season/1",
            "/api/people/1/tv/2",
            "/api/video/2",
            "/api/video/2/stream",
            "/api/video/subtitle/2",
            "/api/image/library/2",
            "/api/image/movie/2/poster",
            "/api/image/tv/2/poster",
            "/api/image/season/2",
            "/api/image/episode/5",
        ).forEach { url -> get(token, url).andExpect { status { isNotFound() } } }

        // unlike the inaccessible one, this subtitle is found and then rejected for its codec
        get(token, "/api/video/subtitle/1").andExpect { status { isBadRequest() } }

        send(HttpMethod.POST, token, "/api/video/2/watch_progress", """{"playbackPositionMillis": 1}""")
            .andExpect { status { isNotFound() } }
        mapOf("MEDIA_ITEM" to 2, "TV_SHOW" to 2, "SEASON" to 2).forEach { [target, id] ->
            send(HttpMethod.PUT, token, "/api/actions/$target/$id/watched", """{"watched": true}""")
                .andExpect { status { isNotFound() } }
        }
    }

    @Test
    fun `orders only accessible libraries`() {
        val token = token(restricted())

        send(HttpMethod.PUT, token, "/api/library/order", """{"ids": [3, 1]}""")
            .andExpect { status { isNoContent() } }
        get(token, "/api/library").andExpect { jsonPath("$[0].id") { value(3) } }
        send(HttpMethod.PUT, token, "/api/library/order", """{"ids": [3, 1, 2, 4]}""")
            .andExpect { status { isBadRequest() } }
    }

    @Test
    fun `permissions open only their own actions`() {
        val viewer = token(restricted())
        val subtitles = token(restricted("subtitles", UserPermission.MANAGE_SUBTITLES))
        val metadata = token(restricted("metadata", UserPermission.EDIT_METADATA))

        get(viewer, "/api/admin/media/1/subtitles").andExpect { status { isForbidden() } }
        get(viewer, "/api/admin/MEDIA_ITEM/1/metadata").andExpect { status { isForbidden() } }

        get(subtitles, "/api/admin/subtitles/languages").andExpect { status { isOk() } }
        get(subtitles, "/api/admin/media/1/subtitles").andExpect { status { isOk() } }
        get(subtitles, "/api/admin/media/2/subtitles").andExpect { status { isNotFound() } }
        get(subtitles, "/api/admin/MEDIA_ITEM/1/metadata").andExpect { status { isForbidden() } }

        get(metadata, "/api/admin/MEDIA_ITEM/1/metadata").andExpect { status { isOk() } }
        get(metadata, "/api/admin/TV_SHOW/1/metadata").andExpect { status { isOk() } }
        get(metadata, "/api/admin/MEDIA_ITEM/2/metadata").andExpect { status { isNotFound() } }
        get(metadata, "/api/admin/TV_SHOW/2/images?type=POSTER").andExpect { status { isNotFound() } }
        get(metadata, "/api/admin/media/1/subtitles").andExpect { status { isForbidden() } }

        listOf(subtitles, metadata).forEach { token ->
            get(token, "/api/admin/users").andExpect { status { isForbidden() } }
            get(token, "/api/admin/settings").andExpect { status { isForbidden() } }
            listOf("LIBRARY", "library").forEach { target ->
                send(HttpMethod.POST, token, "/api/admin/$target/1/refresh", "{}")
                    .andExpect { status { isForbidden() } }
            }
        }
    }

    @Test
    fun `admin changes access of a signed in user`() {
        val user = restricted()
        val token = token(user)
        val admin = token(users.create("admin", PASSWORD, UserRole.ADMIN, allLibraries = false))
        fun update(body: String) = send(HttpMethod.PUT, admin, "/api/admin/users/${user.id}", body)

        get(admin, "/api/library").andExpect { jsonPath("$", hasSize<Any>(4)) }
        get(admin, "/api/authenticated").andExpect {
            jsonPath("$.permissions", containsInAnyOrder("MANAGE_SUBTITLES", "EDIT_METADATA"))
        }
        get(token, "/api/admin/media/2/subtitles").andExpect { status { isForbidden() } }

        update("""{"role": "USER", "permissions": ["MANAGE_SUBTITLES"], "allLibraries": false, "libraryIds": [2], "allowUnrated": false}""")
            .andExpect {
                status { isOk() }
                jsonPath("$.libraryIds", containsInAnyOrder(2))
            }
        get(token, "/api/library").andExpect { jsonPath("$[*].id", containsInAnyOrder(2)) }
        get(token, "/api/admin/media/2/subtitles").andExpect { status { isOk() } }

        update("""{"role": "USER", "permissions": [], "allLibraries": false, "libraryIds": [99], "allowUnrated": false}""")
            .andExpect { status { isBadRequest() } }

        update("""{"role": "USER", "permissions": [], "allLibraries": true, "libraryIds": [], "allowUnrated": false}""")
            .andExpect { status { isOk() } }
        get(token, "/api/library").andExpect { jsonPath("$", hasSize<Any>(4)) }
        get(token, "/api/admin/media/2/subtitles").andExpect { status { isForbidden() } }
    }

    @Test
    fun `lists every parental rating with its age`() {
        get(token(restricted()), "/api/parental_ratings").andExpect {
            status { isOk() }
            jsonPath("$", hasSize<Any>(ParentalRating.entries.size))
            jsonPath("$[?(@.value == 'PG_13')].label") { value("PG-13") }
            jsonPath("$[?(@.value == 'PG_13')].age") { value(13) }
        }
    }

    @Test
    fun `parental limit hides titles rated for older ages`() {
        jdbc.update("update movies set parental_rating = 'PG', parental_age = 10 where id = 1")
        jdbc.update("update movies set parental_rating = 'R', parental_age = 17 where id = 2")
        jdbc.update("update tv_shows set parental_rating = 'TV-14', parental_age = 14 where id = 1")
        jdbc.execute("insert into genres (id, name) select 1000, 'Horror' where not exists (select 1 from genres)")
        jdbc.execute("insert into movie_genres (movie_id, genre_id) values (2, 1000)")
        val user = users.create("child", PASSWORD, UserRole.USER, maxParentalAge = 13)
        val token = token(user)
        val admin = token(users.create("admin", PASSWORD, UserRole.ADMIN, maxParentalAge = 0))
        (1..6).forEach {
            jdbc.update(
                """insert into watch_history (media_item_id, user_id, playback_position_millis, continue_watching)
                    values (?, ?, 1000, true)""",
                it, user.id,
            )
        }
        fun titles(token: String, vararg titles: String) = get(token, "/api/library/featured")
            .andExpect { jsonPath("$[*].title", containsInAnyOrder(*titles)) }

        // an admin has no limits and their filter options aren't shared with others
        titles(admin, "Movie 1", "Movie 2", "Show 1", "Show 2")
        get(admin, "/api/library/library_2/filters").andExpect { jsonPath("$.genres", hasSize<Any>(1)) }

        titles(token, "Movie 1")
        get(token, "/api/library").andExpect { jsonPath("$", hasSize<Any>(4)) }
        get(token, "/api/library/library_2/filters").andExpect {
            jsonPath("$.genres", hasSize<Any>(0))
            jsonPath("$.parentalRatings", hasSize<Any>(0))
        }
        get(token, "/api/video/continue_watching").andExpect { jsonPath("$[*].mediaItemId", containsInAnyOrder(1)) }
        get(token, "/api/people/1").andExpect { jsonPath("$.credits", hasSize<Any>(0)) }
        get(token, "/api/media/1/details").andExpect { status { isOk() } }
        listOf(
            "/api/media/2/details", "/api/video/2/stream", "/api/video/subtitle/2", "/api/image/movie/2/poster",
            "/api/media/tv/1", "/api/media/tv/1/season/1", "/api/video/3", "/api/image/episode/3", "/api/image/season/1",
            // unrated
            "/api/media/tv/2", "/api/video/5",
        ).forEach { url -> get(token, url).andExpect { status { isNotFound() } } }

        users.update(user, UserRole.USER, null, maxParentalAge = 14, allowUnrated = true)
        titles(token, "Movie 1", "Show 1", "Show 2")
        get(token, "/api/media/tv/2").andExpect { status { isOk() } }

        users.update(user, UserRole.USER, null, maxParentalAge = null, allowUnrated = false)
        titles(token, "Movie 1", "Movie 2", "Show 1", "Show 2")
        get(token, "/api/library/library_2/filters").andExpect { jsonPath("$.genres", hasSize<Any>(1)) }
    }

    @Test
    fun `library cover is hidden only when it comes from a title the user cannot access`() {
        jdbc.update("update movies set parental_rating = 'PG', parental_age = 10 where id = 1")
        jdbc.update("update movies set parental_rating = 'R', parental_age = 17 where id = 2")
        jdbc.update("update tv_shows set parental_rating = 'TV-14', parental_age = 14 where id = 1")
        jdbc.update("update tv_shows set parental_rating = 'TV-G', parental_age = 0 where id = 2")
        val file = Files.createTempFile("cover", ".png")
        ImageIO.write(BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", file.toFile())
        (1..4).forEach { id ->
            val imageId = 9000 + id
            jdbc.update(
                "insert into images (id, path, type, width, height) values (?, ?, 'BACKDROP', 1, 1)",
                imageId, file.toString(),
            )
            val [table, titleId] = if (id <= 2) "movies" to id else "tv_shows" to id - 2
            jdbc.update("update $table set backdrop_image_id = ? where id = ?", imageId, titleId)
            jdbc.update("update libraries set image_id = ? where id = ?", imageId, id)
        }
        val child = token(users.create("child", PASSWORD, UserRole.USER, maxParentalAge = 13))
        val admin = token(users.create("admin", PASSWORD, UserRole.ADMIN))
        fun assertCovers(token: String, visible: Set<Int>) {
            get(token, "/api/library").andExpect {
                (1..4).forEach { id ->
                    jsonPath("$[?(@.id == $id && @.imageUrl != null)]") { value(hasSize<Any>(if (id in visible) 1 else 0)) }
                }
            }
            (1..4).forEach { id ->
                get(token, "/api/image/library/$id").andExpect {
                    status { if (id in visible) isOk() else isNotFound() }
                }
            }
        }

        assertCovers(child, setOf(1, 4))
        assertCovers(admin, setOf(1, 2, 3, 4))

        jdbc.update("update libraries set custom_image = true where id = 2")
        assertCovers(child, setOf(1, 2, 4))
    }

    @Test
    fun `user can log in with their password`() {
        users.create("child", PASSWORD, UserRole.USER)
        fun login(password: String) = mockMvc.request(HttpMethod.POST, "/api/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username": "child", "password": "$password"}"""
        }

        login(PASSWORD).andExpect {
            status { isOk() }
            jsonPath("$.token") { isNotEmpty() }
        }
        login("wrong").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `changing the rating of a title changes who can access it`() {
        val token = token(users.create("child", PASSWORD, UserRole.USER, maxParentalAge = 13))
        val admin = token(users.create("admin", PASSWORD, UserRole.ADMIN))
        fun rate(rating: String) = send(
            HttpMethod.PUT, admin, "/api/admin/MEDIA_ITEM/1/metadata",
            """{"title": "Movie 1", "parentalRating": $rating, "lockedFields": []}""",
        )

        get(token, "/api/media/1/details").andExpect { status { isNotFound() } }

        rate("\"PG_13\"").andExpect { status { isNoContent() } }
        get(token, "/api/media/1/details").andExpect {
            status { isOk() }
            jsonPath("$.parentalRating") { value("PG-13") }
        }

        rate("\"R\"").andExpect { status { isNoContent() } }
        get(token, "/api/media/1/details").andExpect { status { isNotFound() } }

        rate("null").andExpect { status { isNoContent() } }
        get(token, "/api/media/1/details").andExpect { status { isNotFound() } }
    }

    @Test
    fun `user can change password after one of their libraries is deleted`() {
        val token = token(restricted())
        get(token, "/api/library").andExpect { jsonPath("$", hasSize<Any>(2)) }

        libraryDeletion.delete(libraries.findLibraryById(1)!!)

        send(
            HttpMethod.PUT, token, "/api/account/password",
            """{"currentPassword": "$PASSWORD", "newPassword": "new-$PASSWORD"}""",
        ).andExpect { status { isNoContent() } }
        get(token, "/api/library").andExpect { jsonPath("$[*].id", containsInAnyOrder(3)) }
    }

    private fun restricted(username: String = "viewer", vararg permissions: UserPermission): StreamhogUser =
        users.create(
            username = username,
            password = PASSWORD,
            role = UserRole.USER,
            permissions = permissions.toSet(),
            allLibraries = false,
            libraryIds = setOf(1, 3),
        )

    private fun token(user: StreamhogUser) = sessions.createSession(user, null)

    private fun get(token: String, url: String) = send(HttpMethod.GET, token, url, null)

    private fun send(method: HttpMethod, token: String, url: String, body: String?): ResultActionsDsl =
        mockMvc.request(method, url) {
            header("Authorization", "Bearer $token")
            body?.let {
                contentType = MediaType.APPLICATION_JSON
                content = it
            }
        }

    companion object {

        private const val PASSWORD = "password123"
    }
}
