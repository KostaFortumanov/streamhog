alter table users
    add column all_libraries boolean not null default true;
alter table users
    add column max_parental_age integer;
alter table users
    add column allow_unrated boolean not null default false;
alter table users
    add column permissions clob not null default '[]';

create table user_libraries
(
    user_id    bigint not null references users (id) on delete cascade,
    library_id bigint not null references libraries (id) on delete cascade,
    primary key (user_id, library_id)
);

alter table movies
    add column parental_age integer after parental_rating;
alter table tv_shows
    add column parental_age integer after parental_rating;

update movies
set parental_rating = upper(trim(parental_rating));
update movies
set parental_age = case
                       when parental_rating in ('G', 'TV-Y', 'TV-G') then 0
                       when parental_rating in ('TV-Y7', 'TV-Y7-FV') then 7
                       when parental_rating in ('PG', 'TV-PG') then 10
                       when parental_rating = 'PG-13' then 13
                       when parental_rating = 'TV-14' then 14
                       when parental_rating in ('R', 'TV-MA') then 17
                       when parental_rating in ('NC-17', 'X') then 18
    end;
update movies
set parental_rating = null
where parental_age is null;

update tv_shows
set parental_rating = upper(trim(parental_rating));
update tv_shows
set parental_age = case
                       when parental_rating in ('G', 'TV-Y', 'TV-G') then 0
                       when parental_rating in ('TV-Y7', 'TV-Y7-FV') then 7
                       when parental_rating in ('PG', 'TV-PG') then 10
                       when parental_rating = 'PG-13' then 13
                       when parental_rating = 'TV-14' then 14
                       when parental_rating in ('R', 'TV-MA') then 17
                       when parental_rating in ('NC-17', 'X') then 18
    end;
update tv_shows
set parental_rating = null
where parental_age is null;
