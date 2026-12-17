drop view if exists v_video_media_item_infos;
create view v_video_media_item_infos as
select mi.id,
       mi.type,
       mi.duration_ms,
       coalesce(m.title, e.title)                          as title,
       coalesce(m.overview, e.overview)                    as overview,
       coalesce(m.backdrop_image_id, ts.backdrop_image_id) as backdrop_id,
       m.id                                                as movie_id,
       ts.id                                               as tv_show_id,
       ts.title                                            as tv_show_title,
       s.number                                            as season_number,
       e.number                                            as episode_number,
       e.end_number                                        as episode_end_number
from media_items mi
         left join movies m on mi.id = m.media_item_id and mi.type = 'MOVIE'
         left join episodes e on mi.id = e.media_item_id and mi.type = 'EPISODE'
         left join seasons s on s.id = e.season_id
         left join tv_shows ts on ts.id = s.tv_show_id
where m.id is not null
   or e.id is not null;
