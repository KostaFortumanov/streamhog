drop view if exists v_next_up;
create view v_next_up as
select ne.watch_history_id,
       ne.user_id,
       ne.tv_show_id,
       ne.media_item_id
from (select wh.id                        as watch_history_id,
             wh.user_id,
             s.tv_show_id                 as tv_show_id,
             (select e1.media_item_id
              from seasons s1
                       join episodes e1 on s1.id = e1.season_id
              where s1.tv_show_id = s.tv_show_id
                and s1.number >= s.number
                and (s1.number, e1.number) > (s.number, e.number)
              order by s1.number, e1.number
                  fetch first 1 row only) as media_item_id
      from watch_history wh
               join episodes e on wh.media_item_id = e.media_item_id
               join seasons s on e.season_id = s.id
      where wh.watched = true
        and s.number != 0
        and not exists (select 1
                        from watch_history wh2
                                 join episodes e2 on wh2.media_item_id = e2.media_item_id
                                 join seasons s2 on e2.season_id = s2.id
                        where wh2.user_id = wh.user_id
                          and wh2.watched = true
                          and s2.tv_show_id = s.tv_show_id
                          and (s2.number, e2.number) > (s.number, e.number))) ne
where ne.media_item_id is not null;

drop view if exists v_library_item;
create view v_library_item as
select u.id                                     as user_id,
       mi.library_id                            as library_id,
       'MOVIES'                                 as library_type,
       m.id                                     as id,
       m.title                                  as title,
       m.sort_title                             as sort_title,
       m.release_date                           as release_date,
       m.poster_image_id                        as poster_image_id,
       m.backdrop_image_id                      as backdrop_image_id,
       m.logo_image_id                          as logo_image_id,
       mi.id                                    as play_media_item_id,
       mi.date_created                          as date_added,
       mi.duration_ms                           as duration_ms,
       coalesce(wh.playback_position_millis, 0) as position_millis,
       coalesce(wh.watched, false)              as watched,
       coalesce(wh.continue_watching, false)    as continue_watching,
       null                                     as remaining_items,
       (select cast(json_objectagg(mer.type: mer.rating) as varchar)
        from movie_external_ratings mer
        where mer.movie_id = m.id)              as ratings
from movies m
         join media_items mi on mi.id = m.media_item_id
         cross join users u
         left join watch_history wh on wh.media_item_id = mi.id and wh.user_id = u.id

union all

select t.user_id,
       t.library_id,
       'TV_SHOWS'                               as library_type,
       t.id,
       t.title,
       t.sort_title,
       t.release_date,
       t.image_id,
       t.backdrop_image_id,
       t.logo_image_id,
       t.play_media_item_id,
       t.date_added,
       pmi.duration_ms                          as duration_ms,
       coalesce(wh.playback_position_millis, 0) as position_millis,
       coalesce(wh.watched, false)              as watched,
       coalesce(wh.continue_watching, false)    as continue_watching,
       t.remaining_items,
       (select cast(json_objectagg(tser.type: tser.rating) as varchar)
        from tv_show_external_ratings tser
        where tser.tv_show_id = t.id)           as ratings
from (select u.id                                        as user_id,
             ts.id                                       as id,
             ts.title                                    as title,
             ts.sort_title                               as sort_title,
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
                     (select nu.media_item_id
                      from v_next_up nu
                      where nu.user_id = u.id
                        and nu.tv_show_id = ts.id),
                     (select e.media_item_id
                      from episodes e
                               join seasons s on e.season_id = s.id
                      where s.tv_show_id = ts.id
                        and e.media_item_id is not null
                        and s.number != 0
                      order by s.number, e.number
                          fetch first 1 row only)
             )                                           as play_media_item_id
      from tv_shows ts
               cross join users u) t
         left join media_items pmi on pmi.id = t.play_media_item_id
         left join watch_history wh on wh.media_item_id = t.play_media_item_id and wh.user_id = t.user_id;
