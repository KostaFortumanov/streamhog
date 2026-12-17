--- Seasons
create index if not exists idx_seasons_tv_show_id_number on seasons (tv_show_id, number);

--- Episodes
create index if not exists idx_episodes_season_id_number on episodes (season_id, number);

--- Watch history
create index if not exists idx_watch_history_user_id_watched on watch_history (user_id, watched);
create index if not exists idx_watch_history_user_continue_watching on watch_history (user_id, continue_watching, last_played);

--- Media item libraries
create index if not exists idx_media_item_libraries_library_id on media_item_libraries (library_id);
