drop view if exists v_next_up;
create view v_next_up as
select ne.watch_history_id,
    ne.user_id,
    mi.id                        as media_item_id,
    mi.type,
    mi.duration_ms,
    (select max(last_played)
     from watch_history wh
              join episodes e on wh.media_item_id = e.media_item_id
              join seasons s on e.season_id = s.id
     where ne.user_id = wh.user_id
       and s.tv_show_id = ts.id) as last_played,
    e.release_date,
    ts.id                        as tv_show_id,
    ts.title                     as tv_show_title,
    ts.thumbnail_image_id        as tv_show_thumbnail_id,
    s.number                     as season_number,
    e.id                         as episode_id,
    e.number                     as episode_number,
    e.title                      as episode_title,
    e.image_id                   as episode_thumbnail_id
from (select wh.id                     as watch_history_id,
          wh.user_id,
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
        and not exists (select 1
                        from watch_history wh2
                                 join episodes e2 on wh2.media_item_id = e2.media_item_id
                                 join seasons s2 on e2.season_id = s2.id
                        where wh2.user_id = wh.user_id
                          and wh2.watched = true
                          and s2.tv_show_id = s.tv_show_id
                          and (s2.number, e2.number) > (s.number, e.number))) ne
         join media_items mi on ne.media_item_id = mi.id
         join episodes e on mi.id = e.media_item_id
         join seasons s on e.season_id = s.id
         join tv_shows ts on s.tv_show_id = ts.id
         left join watch_history nwh on mi.id = nwh.media_item_id and ne.user_id = nwh.user_id
where coalesce(nwh.continue_watching, false) = false;
