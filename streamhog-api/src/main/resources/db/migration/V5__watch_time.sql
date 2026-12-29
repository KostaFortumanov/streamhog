create table watch_time
(
    id             bigint auto_increment primary key,
    user_id        bigint not null references users (id) on delete cascade,
    media_item_id  bigint not null references media_items (id) on delete cascade,
    watched_on     date   not null,
    watched_millis bigint not null,
    unique (user_id, media_item_id, watched_on)
);

create index idx_watch_time_watched_on on watch_time (watched_on);

insert into watch_time (user_id, media_item_id, watched_on, watched_millis)
select user_id, media_item_id, cast(last_streamed as date), playback_position_millis
from watch_history
where last_streamed is not null
  and playback_position_millis > 0;
