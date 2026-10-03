insert into users(username, password, role)
values ('admin', '$2a$10$JZcDe6fPZuSFkVq0L7Ru1uHtNz/PvCYxk3MAuEaYhQftBTTkJahfq', 'ADMIN');

insert into sessions (user_id, token, device_name, last_used)
values (1, '076cbcaff10186062cf9166805a6e991361c4549744464a14a35d4e4065bf4c3', 'DEV', now());

insert into libraries (title, type, slug, sort, paths, date_created)
values ('Tv Shows', 'TV_SHOWS', 'tv_shows', 0, array ['/media/windows/Series'], now()),
       ('Movies', 'MOVIES', 'movies', 1, array ['/media/windows/Movies'], now()),
       ('Animation', 'TV_SHOWS', 'animation', 2, array ['/media/windows/Animation'], now());

insert into app_configuration (config_key, config_value)
values ('transcoding.directory', '/home/kosta/Videos'),
       ('transcoding_video.hardware_acceleration', 'VAAPI'),
       ('transcoding_video.tone_mapping_mode', 'LIBPLACEBO');
