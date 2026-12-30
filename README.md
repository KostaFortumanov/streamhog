# StreamHog

A self-hosted media server for movies and TV shows. StreamHog scans your folders, pulls metadata and artwork
from TMDB / OMDb, tracks watch progress per user and plays in the browser: directly when the browser supports
the file, otherwise as HLS transcoded by ffmpeg (software or VAAPI).

![Home](docs/screenshots/home.webp)

- **Backend**: Kotlin + Spring Boot 4, H2 file database, Flyway migrations (`streamhog-api` and modules)
- **Frontend**: Angular 22 single page app (`streamhog-ng-client`)

## Features

- Movie and TV show libraries with posters, backdrops, logos, cast and ratings (TMDB, IMDb, Rotten Tomatoes, Metacritic)
- Home page with a featured carousel, continue watching, next up and recently added rows
- Browser player with direct play or HLS transcoding (compatible streams are copied), audio and subtitle track selection
- Subtitle search and download from OpenSubtitles
- Multiple users with roles, permissions (manage subtitles, edit metadata) and access to all or selected libraries
- Parental controls per user: an age limit based on US movie and TV ratings, with unrated titles hidden or allowed
- Per-user library order, per-user playback and subtitle style settings
- Admin dashboard with live playback activity, removable login sessions, network, CPU, memory, GPU and storage usage, watch activity per user and watch statistics per title
- Scheduled tasks (library scan, keyframe extraction) and a full server settings UI

## Requirements

| Tool              | Version        | Notes                                                                    |
|-------------------|----------------|--------------------------------------------------------------------------|
| JDK               | 21             | Used by the Gradle Kotlin toolchain; the Gradle wrapper is included      |
| Node.js + npm     | 22+ / npm 11   | For the Angular client                                                   |
| ffmpeg + ffprobe  | recent         | Must be on `PATH`, or set the paths in *Server settings → Transcoding*   |
| TMDB / OMDb key   | optional       | Without one, scans find files but no titles, posters or descriptions     |

For VAAPI hardware transcoding you also need a working `/dev/dri/renderD128` (Intel / AMD).

## Installation

### Install script

`deploy/install.sh` builds the jar and the client, then installs StreamHog as a systemd service behind nginx:

```bash
MEDIA_DIRS="/mnt/movies /mnt/tv" deploy/install.sh
```

It needs JDK 21 and Node.js to build, and `sudo` to install. It also:

- installs nginx if it's missing (pacman, apt, dnf or zypper). If `/etc/nginx/nginx.conf` doesn't include
  `conf.d/*.conf`, it is replaced with `deploy/nginx.conf` and the original is saved as
  `nginx.conf.orig`
- creates a `streamhog` system user and puts the jar, client and `data/` in the install directory
- fills in the `deploy/streamhog.service` and `deploy/streamhog.nginx.conf` templates and starts both services

| Variable     | Default          | Meaning                                                                          |
|--------------|------------------|----------------------------------------------------------------------------------|
| `DEST`       | `/srv/streamhog` | Install directory (jar, client, database, metadata, cache). Not under `/home`    |
| `HTTP_PORT`  | `8090`           | Port nginx listens on                                                            |
| `API_PORT`   | `8091`           | Backend port, bound to `127.0.0.1`                                               |
| `MEDIA_DIRS` |                  | Space-separated media folders the service may **write** to (subtitle downloads)  |
| `JAVA`       | auto-detected    | Java 21+ binary for the service (`$JAVA_HOME`, `java` on `PATH`, `/usr/lib/jvm`) |
| `JAVA_OPTS`  | `-Xmx1g`         | JVM options                                                                      |

The settings are saved to `/etc/streamhog/install.env`, so to upgrade just pull and run `deploy/install.sh`
again. A variable passed on the command line replaces the saved value. Set `SKIP_BUILD=1` to install
artifacts you already built. Flyway migrates the database on startup, so an upgrade first backs up the
database (`streamhog-pre-upgrade-*.tar`, see [Backup and restore](#backup-and-restore)); `SKIP_BACKUP=1` skips that.

The service user still needs read access to your media folders (and write access for subtitle downloads); see
[Media folder permissions](#media-folder-permissions). On SELinux systems
(Fedora/RHEL) nginx also needs `sudo setsebool -P httpd_can_network_connect 1` and, for a non-standard
`HTTP_PORT`, `sudo semanage port -a -t http_port_t -p tcp 8090`. Then open <http://your-server:8090>
and go through the [first-run setup](#first-run-setup).

### Media folder permissions

The service runs as the `streamhog` user, which needs read access to your media folders. To download subtitles
(saved next to the video) it also needs write access to the folders, and they must be listed in `MEDIA_DIRS`.
Grant it with ACLs, for example:

```bash
sudo setfacl -R -m g:streamhog:rX /mnt/movies                                          # read only
sudo find /mnt/movies -type d -exec setfacl -m g:streamhog:rwx -m d:g:streamhog:rwx {} +  # + subtitle downloads
```

The default ACL (`d:`) covers folders added later. Add your own user to the `streamhog` group
(`sudo usermod -aG streamhog $USER`) to edit or delete the subtitle files the service creates. On NTFS (`ntfs3`)
mount with the `acl` option; `uid`/`gid`/`umask` mount options don't apply to files that already carry stored Linux
permissions.

If you point *Transcoding directory* or *Metadata directory* outside `DEST`, add it to `MEDIA_DIRS` too, since
the service can only write to the install directory and those folders.

Logs: `journalctl -u streamhog -f`.

### Manual install

To install by hand, or on a system the script doesn't fit, build the artifacts:

```bash
./gradlew :streamhog-api:bootJar                     # streamhog-api/build/libs/streamhog-api.jar
cd streamhog-ng-client && npm ci && npm run build    # dist/streamhog-ng-client/browser/
```

The jar does not serve the client. Serve the static files with a reverse proxy that forwards `/api` to the
backend and falls back to `index.html` for client routes. The proxy should also pass websocket upgrades under
`/api`; without them the admin dashboard falls back to polling. Run the jar (Java 21+) from the directory that
should hold `data/` (database, metadata, cache, transcodes):

```bash
cd /srv/streamhog && java -jar streamhog-api.jar --server.port=8091 --server.address=127.0.0.1
```

Use the files in `deploy/` as a reference: `streamhog.service` (systemd unit with hardening),
`streamhog.nginx.conf` (nginx site) and `nginx.conf` (minimal main config). The service and site files are
templates: replace the `@PLACEHOLDERS@` the way `install.sh` does.

### Backup and restore

```bash
deploy/backup.sh                         # database only, while the service keeps running
deploy/backup.sh --metadata              # also posters, backdrops and other files in <DEST>/data/metadata
deploy/restore.sh --list                 # list backups
deploy/restore.sh streamhog-20261217-204100.tar
```

Backups are tar files in `<DEST>/backups` (`BACKUP_DIR` to change it). `backup.sh` keeps the newest 10
(`BACKUP_KEEP`, `0` keeps all); for a daily backup, run it from cron or a systemd timer as root.

`restore.sh` asks for confirmation (`-y` to skip it), stops the service, saves the current database as
`streamhog-pre-restore-*.tar`, restores and starts the service again. If the backup has metadata, the current
`data/metadata` is moved aside to `metadata.pre-restore-*`. A backup without metadata keeps the current images;
images the restored database doesn't know about stay on disk unused. Backups from older versions are migrated on
startup; a backup from a newer version needs that version installed first.

## First-run setup

On an empty database the app opens a three-step setup wizard:

| 1. Admin account                                         | 2. Metadata providers                                         | 3. Libraries                                                  |
|----------------------------------------------------------|---------------------------------------------------------------|---------------------------------------------------------------|
| ![Admin account](docs/screenshots/setup-1-admin.webp)    | ![Metadata providers](docs/screenshots/setup-2-metadata.webp) | ![Libraries](docs/screenshots/setup-3-libraries.webp)         |

1. **Admin account**: choose a username and password (at least 8 characters).
2. **Metadata**: paste a TMDB *read access token* (themoviedb.org → Settings → API) and/or an OMDb API key.
   *Test keys* checks them. You can skip this and add keys later.
3. **Libraries**: add one or more libraries (title, type *Movies* or *TV shows*, one or more folders).
   *Finish setup* saves them and starts the first scan.

After the scan finishes, the libraries appear in the sidebar.

## Naming your files

**Movies**

```
Movies/Heat (1995)/Heat (1995).mkv
Movies/Heat.1995.1080p.mkv
```

**TV shows**

```
TV/The Office (2005)/Season 3/The Office S03E01.mkv
TV/The Office (2005)/The.Office.S03.E01.mkv
```

**Multi-episode files**

```
The Office S03E24E25.mkv
The Office S03E24-E25.mkv
The Office S03E24-25.mkv
```

## Configuration

Almost everything is configured in the UI and stored in the database (`app_configuration`), not in YAML.

| Group (Server settings tab) | What it controls                                                                | Defaults                                     |
|-----------------------------|---------------------------------------------------------------------------------|----------------------------------------------|
| Metadata                    | TMDB token, OMDb key, provider order, merging OMDb ratings into TMDB            |                                              |
| OpenSubtitles               | API key and optional account for subtitle downloads                             |                                              |
| Library scanning            | Metadata/image directory, scan threads, thumbnail extraction, ffprobe options   | `./data/metadata`                            |
| Playback                    | Continue watching thresholds, progress report interval                          |                                              |
| Transcoding                 | ffmpeg/ffprobe paths, segment length, concurrent jobs, transcode and cache dirs | `ffmpeg`, `./data/transcode`, `./data/cache` |
| Video / Audio transcoding   | Hardware acceleration (none / VAAPI), quality, max height, tone mapping, codecs | software libx264                             |
| Security                    | Secure auth cookie (enable behind HTTPS)                                        | off                                          |

Relative paths are resolved against the backend's working directory.

Spring settings live in `streamhog-api/src/main/resources/application.yaml`. The usual overrides are:

```bash
--server.port=8080
--spring.datasource.url=jdbc:h2:file:/srv/streamhog/data/streamhogdb;AUTO_SERVER=TRUE
```

## Development

### Running locally

Run the backend and the client in two terminals.

#### Backend (port 8080)

```bash
./gradlew :streamhog-api:bootRun
```

The H2 database is created at `./data/streamhogdb` **relative to the working directory**. `bootRun` runs inside
`streamhog-api/`, so the database ends up at `streamhog-api/data/`. To use the repo-level `data/` folder
(the same one IntelliJ uses when its working directory is the repo root), pass an absolute URL:

```bash
./gradlew :streamhog-api:bootRun --args="--spring.datasource.url=jdbc:h2:file:$PWD/data/streamhogdb;AUTO_SERVER=TRUE"
```

`AUTO_SERVER=TRUE` lets an IDE database console or the H2 shell open the same file while the server is running.

#### Client (port 4200)

```bash
cd streamhog-ng-client
npm install
npm start
```

`npm start` runs `ng serve` with `proxy.conf.json`, which forwards `/api` to `http://localhost:8080`.
Open <http://localhost:4200> and go through the [first-run setup](#first-run-setup).

### Dev profile

The `dev` Spring profile adds `db/migration-dev` to Flyway, which seeds a fresh database with an `admin` user
(password `admin123`), three libraries and some transcoding settings, so you can skip the wizard:

```bash
./gradlew :streamhog-api:bootRun --args="--spring.profiles.active=dev"
```

The seeded library folders (`/media/windows/...`) and transcoding directory are specific to the author's machine.
Change them in *Server settings → Libraries / Transcoding* or edit
`streamhog-api/src/main/resources/db/migration-dev/V1.1.0__init_data.sql` before the first start.
The seed only runs when the database is created, so delete `data/streamhogdb.mv.db` to start over.

### Project layout

| Module                    | Purpose                                                              |
|---------------------------|----------------------------------------------------------------------|
| `streamhog-api`           | Spring Boot app: REST controllers, Flyway migrations, entry point    |
| `streamhog-library`       | Libraries, scanning (ffprobe), watch history, transcoding and HLS    |
| `streamhog-configuration` | Typed server and user settings stored in the database                |
| `streamhog-security`      | Users, sessions, token/cookie authentication                         |
| `streamhog-tmdb`          | TMDB metadata client                                                 |
| `streamhog-omdb`          | OMDb metadata client                                                 |
| `streamhog-opensubtitles` | OpenSubtitles search and download                                    |
| `streamhog-commons`       | Shared utilities and configuration                                   |
| `build-logic`             | Gradle convention plugins (`streamhog.kotlin-conventions`, ...)      |
| `streamhog-ng-client`     | Angular client                                                       |

### Tests

```bash
./gradlew test
```

### Regenerating the API client

`streamhog-ng-client/src/api` is generated from the backend's OpenAPI spec. With the backend running on 8080:

```bash
cd streamhog-ng-client && npm run generate
```

### Working with the database directly

The database is a plain H2 file, which is handy for inspecting data or simulating states (watch progress,
broken metadata, and so on). Connection settings: URL `jdbc:h2:file:<path>/data/streamhogdb;AUTO_SERVER=TRUE`,
user `sa`, password `password`. With `AUTO_SERVER=TRUE` you can connect while the server is running, from an
IDE or with the H2 shell bundled in the Gradle cache:

```bash
H2=$(ls ~/.gradle/caches/modules-2/files-2.1/com.h2database/h2/*/*/h2-*.jar | head -1)
java -cp "$H2" org.h2.tools.Shell \
  -url "jdbc:h2:file:$PWD/data/streamhogdb;AUTO_SERVER=TRUE" -user sa -password password
```

Back up before experimenting with `BACKUP TO 'backup.zip';`. Image rows store absolute file paths, so deleting
libraries or images on a *copy* of the database still deletes the real files under the metadata directory.

## Screenshots

| Movies library                                         | TV show                                                  |
|--------------------------------------------------------|----------------------------------------------------------|
| ![Movies](docs/screenshots/library-movies.webp)        | ![TV show](docs/screenshots/tv-show-details.webp)        |

| Movie details                                          | Season                                                   |
|--------------------------------------------------------|----------------------------------------------------------|
| ![Movie](docs/screenshots/movie-details.webp)          | ![Season](docs/screenshots/season-details.webp)          |

| Person                                                 | TV shows library                                         |
|--------------------------------------------------------|----------------------------------------------------------|
| ![Person](docs/screenshots/person-details.webp)        | ![TV shows](docs/screenshots/library-tv.webp)            |

| Server settings: libraries                             | Server settings: scheduled tasks                         |
|--------------------------------------------------------|----------------------------------------------------------|
| ![Libraries](docs/screenshots/settings-libraries.webp) | ![Tasks](docs/screenshots/settings-tasks.webp)           |

| Server settings: video transcoding                         | User settings: subtitles                          |
|------------------------------------------------------------|---------------------------------------------------|
| ![Transcoding](docs/screenshots/settings-transcoding.webp) | ![Subtitles](docs/screenshots/user-settings.webp) |

## License

GPL-2.0, see [LICENSE](LICENSE).
