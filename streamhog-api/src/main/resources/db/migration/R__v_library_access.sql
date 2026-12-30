create
or replace view v_user_library_access as
select u.id                                                             as user_id,
       l.id                                                             as library_id,
       case when u.role = 'ADMIN' then null else u.max_parental_age end as max_parental_age,
       u.allow_unrated                                                  as allow_unrated
from users u
         cross join libraries l
where u.role = 'ADMIN'
   or u.all_libraries
   or exists (select 1
              from user_libraries ul
              where ul.user_id = u.id
                and ul.library_id = l.id);

create
or replace view v_user_media_access as
select a.user_id         as user_id,
       mil.library_id    as library_id,
       mil.media_item_id as media_item_id
from media_item_libraries mil
         join v_user_library_access a on a.library_id = mil.library_id
         left join movies m on m.media_item_id = mil.media_item_id
         left join episodes e on e.media_item_id = mil.media_item_id
         left join seasons s on s.id = e.season_id
         left join tv_shows ts on ts.id = s.tv_show_id
where a.max_parental_age is null
   or coalesce(coalesce(m.parental_age, ts.parental_age) <= a.max_parental_age, a.allow_unrated);
