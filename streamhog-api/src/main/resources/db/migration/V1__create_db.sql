create table libraries
(
    id           bigint auto_increment primary key,
    title        text                        not null unique,
    type         text                        not null,
    paths        text array                  not null default array [],
    date_created timestamp without time zone not null default current_timestamp
);

create table users
(
    id           bigint auto_increment primary key,
    username     text not null unique,
    password     text not null,
    role         text not null,
    date_created timestamp without time zone default current_timestamp
);

create table sessions
(
    id           bigint auto_increment primary key,
    user_id      bigint                      not null references users (id),
    token        text                        not null,
    device_name  text                        not null,
    date_created timestamp without time zone not null default current_timestamp,
    last_used    timestamp without time zone
);
