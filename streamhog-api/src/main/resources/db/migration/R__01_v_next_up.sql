drop view if exists v_next_up;
create view v_next_up as
select ne.watch_history_id,
    ne.user_id,
    ne.tv_show_id,
    ne.media_item_id,
    (select max(wh.last_played)
     from watch_history wh
              join episodes e on wh.media_item_id = e.media_item_id
              join seasons s on e.season_id = s.id
     where wh.user_id = ne.user_id
       and s.tv_show_id = ne.tv_show_id) as last_played
from (select wh.id                     as watch_history_id,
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
        and not exists (select 1
                        from watch_history wh2
                                 join episodes e2 on wh2.media_item_id = e2.media_item_id
                                 join seasons s2 on e2.season_id = s2.id
                        where wh2.user_id = wh.user_id
                          and wh2.watched = true
                          and s2.tv_show_id = s.tv_show_id
                          and (s2.number, e2.number) > (s.number, e.number))) ne
where ne.media_item_id is not null;
