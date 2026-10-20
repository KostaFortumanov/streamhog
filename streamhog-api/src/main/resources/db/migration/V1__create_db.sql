create table images
(
    id     bigint auto_increment primary key,
    path   text    not null,
    type   text    not null,
    width  integer not null,
    height integer not null
);

create table libraries
(
    id                  bigint auto_increment primary key,
    title               text                        not null unique,
    slug                text                        not null unique,
    type                text                        not null,
    sort                integer                     not null default 0,
    paths               text array                  not null default array [],
    date_created        timestamp without time zone not null default current_timestamp,
    image_id            bigint                      references images (id) on delete set null,
    date_last_refreshed timestamp without time zone,
    custom_image        boolean                     not null default false
);

create table media_items
(
    id                 bigint auto_increment primary key,
    path               text                        not null,
    container          text                        not null,
    duration_ms        bigint                      not null,
    size_bytes         bigint                      not null,
    total_bitrate      bigint                      not null,
    type               text                        not null,
    media_type         text                        not null,
    library_id         bigint                      not null references libraries (id) on delete cascade,
    date_created       timestamp without time zone not null default current_timestamp,
    date_last_modified timestamp without time zone not null default current_timestamp,
    date_added         timestamp without time zone not null default current_timestamp,
    unique (library_id, path)
);

create table media_item_streams
(
    id                 bigint auto_increment primary key,
    media_item_id      bigint  not null references media_items (id) on delete cascade,
    index              integer not null,
    codec              text    not null,
    type               text    not null,
    profile            text,
    level              integer,
    codec_tag          text,
    width              integer,
    height             integer,
    aspect_ratio       text,
    anamorphic         boolean not null,
    interlaced         boolean not null,
    average_frame_rate real,
    real_frame_rate    real,
    bitrate            bigint,
    bit_depth          integer,
    video_range        text,
    video_range_type   text,
    color_space        text,
    color_transfer     text,
    color_primaries    text,
    pixel_format       text,
    sample_rate        text,
    channels           integer,
    channel_layout     text,
    is_default         boolean not null,
    is_forced          boolean not null,
    hearing_impaired   boolean not null,
    language           text,
    title              text,
    is_external        boolean not null,
    path               text
);

create table media_item_chapters
(
    id            bigint auto_increment primary key,
    media_item_id bigint not null references media_items (id) on delete cascade,
    title         text   not null,
    start_ms      bigint not null
);

create table movies
(
    id                 bigint auto_increment primary key,
    title              text   not null,
    sort_title         text   not null,
    original_title     text,
    overview           text,
    parental_rating    text,
    release_date       text,
    runtime            text,
    language           text,
    media_item_id      bigint not null references media_items (id) on delete cascade,
    poster_image_id    bigint references images (id),
    backdrop_image_id  bigint references images (id),
    thumbnail_image_id bigint references images (id),
    logo_image_id      bigint references images (id),
    external_ids       clob   not null default '{}',
    locked_fields      clob   not null default '[]'
);

create table tv_shows
(
    id                 bigint auto_increment primary key,
    title              text not null,
    sort_title         text not null,
    original_title     text,
    overview           text,
    parental_rating    text,
    release_date       text,
    runtime            text,
    language           text,
    status             text,
    path               text not null unique,
    poster_image_id    bigint references images (id),
    backdrop_image_id  bigint references images (id),
    thumbnail_image_id bigint references images (id),
    logo_image_id      bigint references images (id),
    external_ids       clob not null default '{}',
    locked_fields      clob not null default '[]',
    episode_order      text not null default 'AIRED',
    episode_orders     clob not null default '[]'
);

create table seasons
(
    id            bigint auto_increment primary key,
    title         text    not null,
    number        integer not null,
    overview      text,
    release_date  date,
    image_id      bigint references images (id),
    tv_show_id    bigint  not null references tv_shows (id) on delete cascade,
    locked_fields clob    not null default '[]'
);

create table episodes
(
    id            bigint auto_increment primary key,
    title         text    not null,
    number        integer not null,
    overview      text,
    release_date  date,
    media_item_id bigint references media_items (id) on delete cascade,
    image_id      bigint references images (id),
    season_id     bigint references seasons (id) on delete cascade,
    external_ids  clob    not null default '{}',
    locked_fields clob    not null default '[]'
);

create table genres
(
    id   bigint auto_increment primary key,
    name varchar_ignorecase not null unique
);

create table movie_genres
(
    id       bigint auto_increment primary key,
    movie_id bigint not null references movies (id) on delete cascade,
    genre_id bigint not null references genres (id),
    unique (movie_id, genre_id)
);

create table tv_show_genres
(
    id         bigint auto_increment primary key,
    tv_show_id bigint not null references tv_shows (id) on delete cascade,
    genre_id   bigint not null references genres (id),
    unique (tv_show_id, genre_id)
);

create table keywords
(
    id   bigint auto_increment primary key,
    name varchar_ignorecase not null unique
);

create table movie_keywords
(
    id         bigint auto_increment primary key,
    movie_id   bigint not null references movies (id) on delete cascade,
    keyword_id bigint not null references keywords (id),
    unique (movie_id, keyword_id)
);

create table tv_show_keywords
(
    id         bigint auto_increment primary key,
    tv_show_id bigint not null references tv_shows (id) on delete cascade,
    keyword_id bigint not null references keywords (id),
    unique (tv_show_id, keyword_id)
);

create table people
(
    id                 bigint auto_increment primary key,
    name               varchar_ignorecase not null unique,
    external_ids       clob               not null default '{}',
    overview           text,
    birthday           date,
    deathday           date,
    birthplace         text,
    image_id           bigint references images (id),
    has_external_data  boolean            not null default false,
    date_last_modified timestamp without time zone
);

create table movie_people
(
    id        bigint auto_increment primary key,
    movie_id  bigint  not null references movies (id) on delete cascade,
    person_id bigint  not null references people (id),
    role      text    not null,
    sort      integer not null default 0,
    unique (movie_id, person_id, role)
);

create table tv_show_people
(
    id         bigint auto_increment primary key,
    tv_show_id bigint  not null references tv_shows (id) on delete cascade,
    person_id  bigint  not null references people (id),
    role       text    not null,
    sort       integer not null default 0,
    unique (tv_show_id, person_id, role)
);

create table episode_people
(
    id                  bigint auto_increment primary key,
    episode_id          bigint  not null references episodes (id) on delete cascade,
    person_id           bigint  not null references people (id),
    role                text    not null,
    episode_person_type text    not null,
    sort                integer not null default 0,
    unique (episode_id, person_id, role)
);

create table movie_external_ratings
(
    id       bigint auto_increment primary key,
    rating   text   not null,
    type     text   not null,
    movie_id bigint not null references movies (id) on delete cascade,
    unique (movie_id, type)
);

create table tv_show_external_ratings
(
    id         bigint auto_increment primary key,
    rating     text   not null,
    type       text   not null,
    tv_show_id bigint not null references tv_shows (id) on delete cascade,
    unique (tv_show_id, type)
);

create table episode_external_ratings
(
    id         bigint auto_increment primary key,
    rating     text   not null,
    type       text   not null,
    episode_id bigint not null references episodes (id) on delete cascade,
    unique (episode_id, type)
);

create table users
(
    id           bigint auto_increment primary key,
    username     text not null unique,
    password     text not null,
    role         text not null,
    date_created timestamp without time zone default current_timestamp
);

create table sessions
(
    id           bigint auto_increment primary key,
    user_id      bigint                      not null references users (id) on delete cascade,
    token        text                        not null,
    device_name  text                        not null,
    date_created timestamp without time zone not null default current_timestamp,
    last_used    timestamp without time zone
);

create table watch_history
(
    id                       bigint auto_increment primary key,
    media_item_id            bigint                      not null references media_items (id) on delete cascade,
    user_id                  bigint                      not null references users (id) on delete cascade,
    playback_position_millis bigint                      not null,
    watched                  boolean                     not null default false,
    continue_watching        boolean                     not null default false,
    last_played              timestamp without time zone not null default current_timestamp,
    play_count               integer                     not null default 0,
    audio_stream_id          bigint                      references media_item_streams (id) on delete set null,
    subtitle_stream_id       bigint                      references media_item_streams (id) on delete set null,
    unique (media_item_id, user_id)
);

create table app_configuration
(
    config_key   text primary key,
    config_value text not null
);

create table user_configuration
(
    id           bigint auto_increment primary key,
    user_id      bigint not null references users (id) on delete cascade,
    config_key   text   not null,
    config_value text   not null,
    unique (user_id, config_key)
);

create table user_library_order
(
    id         bigint auto_increment primary key,
    user_id    bigint  not null references users (id) on delete cascade,
    library_id bigint  not null references libraries (id) on delete cascade,
    sort       integer not null,
    unique (user_id, library_id)
);

create table scheduled_tasks
(
    task_key         text primary key,
    enabled          boolean not null,
    occurrence       text    not null,
    interval_minutes integer,
    time_of_day      time,
    day_of_week      text,
    last_started     timestamp without time zone,
    last_finished    timestamp without time zone,
    last_result      text,
    last_error       text
);
