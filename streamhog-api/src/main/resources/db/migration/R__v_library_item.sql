drop view if exists v_library_item;
create view v_library_item as
select u.id                                  as user_id,
    mi.library_id                            as library_id,
    'MOVIES'                                 as library_type,
    m.id                                     as id,
    m.title                                  as title,
    m.release_date                           as release_date,
    m.poster_image_id                        as poster_image_id,
    m.backdrop_image_id                      as backdrop_image_id,
    m.logo_image_id                          as logo_image_id,
    mi.id                                    as play_media_item_id,
    mi.date_created                          as date_added,
    mi.duration_ms                           as duration_ms,
    coalesce(wh.playback_position_millis, 0) as position_millis,
    coalesce(wh.watched, false)              as watched,
    null                                     as remaining_items,
    mer.rating                               as community_rating
from movies m
         join media_items mi on mi.id = m.media_item_id
         cross join users u
         left join watch_history wh on wh.media_item_id = mi.id and wh.user_id = u.id
         left join movie_external_ratings mer on m.id = mer.movie_id and mer.type = 'COMMUNITY'

union all

select t.user_id,
    t.library_id,
    'TV_SHOWS'                               as library_type,
    t.id,
    t.title,
    t.release_date,
    t.image_id,
    t.backdrop_image_id,
    t.logo_image_id,
    t.play_media_item_id,
    t.date_added,
    pmi.duration_ms                          as duration_ms,
    coalesce(wh.playback_position_millis, 0) as position_millis,
    coalesce(wh.watched, false)              as watched,
    t.remaining_items,
    tser.rating                              as community_rating
from (select u.id                                     as user_id,
          ts.id                                       as id,
          ts.title                                    as title,
          ts.release_date                             as release_date,
          ts.poster_image_id                          as image_id,
          ts.backdrop_image_id                        as backdrop_image_id,
          ts.logo_image_id                            as logo_image_id,
          (select mi2.library_id
           from episodes e
                    join media_items mi2 on e.media_item_id = mi2.id
                    join seasons s on e.season_id = s.id
           where s.tv_show_id = ts.id
               fetch first 1 row only)                as library_id,
          (select max(mi2.date_created)
           from episodes e
                    join media_items mi2 on e.media_item_id = mi2.id
                    join seasons s on e.season_id = s.id
           where s.tv_show_id = ts.id)                as date_added,
          (select count(*)
           from episodes e
                    join seasons s on e.season_id = s.id
           where s.tv_show_id = ts.id
             and not exists (select 1
                             from watch_history w
                             where w.media_item_id = e.media_item_id
                               and w.user_id = u.id
                               and w.watched = true)) as remaining_items,
          coalesce(
                  (select e.media_item_id
                   from episodes e
                            join seasons s on e.season_id = s.id
                   where s.tv_show_id = ts.id
                     and e.media_item_id is not null
                     and not exists (select 1
                                     from watch_history w
                                     where w.media_item_id = e.media_item_id
                                       and w.user_id = u.id
                                       and w.watched = true)
                   order by s.number, e.number
                       fetch first 1 row only),
                  (select e.media_item_id
                   from episodes e
                            join seasons s on e.season_id = s.id
                   where s.tv_show_id = ts.id
                     and e.media_item_id is not null
                   order by s.number, e.number
                       fetch first 1 row only)
          )                                           as play_media_item_id
      from tv_shows ts
               cross join users u) t
         left join media_items pmi on pmi.id = t.play_media_item_id
         left join watch_history wh on wh.media_item_id = t.play_media_item_id and wh.user_id = t.user_id
         left join tv_show_external_ratings tser on t.id = tser.tv_show_id and tser.type = 'COMMUNITY';
