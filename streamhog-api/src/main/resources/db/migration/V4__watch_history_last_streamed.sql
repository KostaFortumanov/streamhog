alter table watch_history
    add column last_streamed timestamp without time zone after last_played;

update watch_history
set last_streamed = last_played
where playback_position_millis > 0;
