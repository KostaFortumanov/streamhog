alter table media_items
    add column file_hash text after size_bytes;

create table media_item_libraries
(
    id            bigint auto_increment primary key,
    media_item_id bigint not null references media_items (id) on delete cascade,
    library_id    bigint not null references libraries (id) on delete cascade,
    unique (media_item_id, library_id)
);

insert into media_item_libraries (media_item_id, library_id)
select id, library_id
from media_items;

drop view if exists v_library_item;

create alias if not exists column_constraint for 'me.fortumanov.streamhog.migration.MigrationFunctions.columnConstraint';

execute immediate 'alter table media_items drop constraint '
    || column_constraint('media_items', 'library_id', 'UNIQUE');
execute immediate 'alter table media_items drop constraint '
    || column_constraint('media_items', 'library_id', 'FOREIGN KEY');

alter table media_items
    drop column library_id;

alter table media_items
    add constraint uq_media_items_path unique (path);
