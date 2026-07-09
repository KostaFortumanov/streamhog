--- People
create index if not exists idx_people_name on people (name);

--- Seasons
create index if not exists idx_seasons_tv_show_id_number on seasons (tv_show_id, number);

--- Watch history
create index if not exists idx_watch_history_user_id_watched on watch_history (user_id, watched);
