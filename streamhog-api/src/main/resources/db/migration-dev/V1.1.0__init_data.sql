insert into USERS(username, password, role)
values ('admin', '$2a$10$9xn3JQbWSlA8y1xprBhVCucxJdPI09NDQiuAJPIQzGHRCwgr1B7t2', 'ADMIN');

insert into SESSIONS (USER_ID, TOKEN, DEVICE_NAME, LAST_USED)
values (1, '076cbcaff10186062cf9166805a6e991361c4549744464a14a35d4e4065bf4c3', 'DEV', now());

insert into LIBRARIES (TITLE, TYPE, PATHS, DATE_CREATED)
values ('Movies', 'MOVIES', array ['/media/windows/Movies'], now()),
       ('Tv Shows', 'TV_SHOWS', array ['/media/windows/Series'], now());
