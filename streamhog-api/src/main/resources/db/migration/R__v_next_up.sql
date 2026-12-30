drop view if exists v_next_up;
create view v_next_up as
select lw.watch_history_id,
       lw.user_id,
       lw.tv_show_id,
       lw.media_item_id
from (select last.watch_history_id,
             last.user_id,
             last.tv_show_id,
             (select e1.media_item_id
              from seasons s1
                       join episodes e1 on s1.id = e1.season_id
              where s1.tv_show_id = last.tv_show_id
                and (s1.number > last.season_number
                  or (s1.number = last.season_number and e1.number > last.episode_number))
              order by s1.number, e1.number
                  fetch first 1 row only) as media_item_id
      from (select wh.id    as  watch_history_id,
                   wh.user_id,
                   s.tv_show_id,
                   s.number as  season_number,
                   e.number as  episode_number,
                   row_number() over (partition by wh.user_id, s.tv_show_id
                       order by s.number desc, e.number desc) as position
            from watch_history wh
                join episodes e
            on wh.media_item_id = e.media_item_id
                join seasons s on e.season_id = s.id
            where wh.watched = true
              and s.number != 0) last
      where last.position = 1) lw
where lw.media_item_id is not null
  and exists (select 1
              from v_user_media_access a
              where a.media_item_id = lw.media_item_id
                and a.user_id = lw.user_id);

drop view if exists v_library_item;
create view v_library_item as
select a.user_id                                as user_id,
       mil.library_id                           as library_id,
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
       null                                     as total_items,
       m.parental_rating                        as parental_rating,
       (select cast(replace(mer.rating, ',', '.') as decimal(4, 2))
        from movie_external_ratings mer
        where mer.movie_id = m.id
          and mer.type = 'COMMUNITY')           as community_rating,
       (select cast(json_objectagg(mer.type: mer.rating) as varchar)
        from movie_external_ratings mer
        where mer.movie_id = m.id)              as ratings
from movies m
         join media_items mi on mi.id = m.media_item_id
         join media_item_libraries mil on mil.media_item_id = mi.id
         join v_user_library_access a on a.library_id = mil.library_id
         left join watch_history wh on wh.media_item_id = mi.id and wh.user_id = a.user_id
where (a.max_parental_age is null
    or coalesce(m.parental_age <= a.max_parental_age, a.allow_unrated))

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
       t.total_items,
       t.parental_rating,
       (select cast(replace(tser.rating, ',', '.') as decimal(4, 2))
        from tv_show_external_ratings tser
        where tser.tv_show_id = t.id
          and tser.type = 'COMMUNITY')          as community_rating,
       (select cast(json_objectagg(tser.type: tser.rating) as varchar)
        from tv_show_external_ratings tser
        where tser.tv_show_id = t.id)           as ratings
from (select lw.user_id,
             lw.id,
             lw.title,
             lw.sort_title,
             lw.release_date,
             lw.image_id,
             lw.backdrop_image_id,
             lw.logo_image_id,
             lw.library_id,
             lw.date_added,
             lw.remaining_items,
             lw.total_items,
             lw.parental_rating,
             coalesce(
                     (select e1.media_item_id
                      from seasons s1
                               join episodes e1 on s1.id = e1.season_id
                      where s1.tv_show_id = lw.id
                        and s1.number * 100000 + e1.number > lw.last_watched_position
                      order by s1.number, e1.number
                          fetch first 1 row only),
                     (select e.media_item_id
                      from episodes e
                               join seasons s on e.season_id = s.id
                      where s.tv_show_id = lw.id
                        and e.media_item_id is not null
                        and s.number != 0
                      order by s.number, e.number
                          fetch first 1 row only)
             ) as play_media_item_id
      from (select a.user_id                                   as user_id,
                   ts.id                                       as id,
                   ts.title                                    as title,
                   ts.sort_title                               as sort_title,
                   ts.release_date                             as release_date,
                   ts.poster_image_id                          as image_id,
                   ts.backdrop_image_id                        as backdrop_image_id,
                   ts.logo_image_id                            as logo_image_id,
                   ts.parental_rating                          as parental_rating,
                   tl.library_id                               as library_id,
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
                                        and w.user_id = a.user_id
                                        and w.watched = true)) as remaining_items,
                   (select count(*)
                    from episodes e
                             join seasons s on e.season_id = s.id
                    where s.tv_show_id = ts.id)                as total_items,
                   (select max(s.number * 100000 + e.number)
                    from seasons s
                             join episodes e on e.season_id = s.id
                    where s.tv_show_id = ts.id
                      and s.number != 0
                and exists (select 1
                from watch_history w
                where w.media_item_id = e.media_item_id
                and w.user_id = a.user_id
                and w.watched = true)) as last_watched_position from tv_shows ts
                     join (select distinct s.tv_show_id, mil.library_id
                           from episodes e
                                    join seasons s on e.season_id = s.id
                                    join media_item_libraries mil on mil.media_item_id = e.media_item_id) tl
      on tl.tv_show_id = ts.id
          join v_user_library_access a on a.library_id = tl.library_id
      where (a.max_parental_age is null
         or coalesce (ts.parental_age <= a.max_parental_age
          , a.allow_unrated))) lw) t
         left join media_items pmi on pmi.id = t.play_media_item_id
         left join watch_history wh on wh.media_item_id = t.play_media_item_id and wh.user_id = t.user_id;
