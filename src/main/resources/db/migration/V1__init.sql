create table category (
    id      bigserial primary key,
    name    varchar(100) not null unique
);

create table task (
    id          bigserial primary key,
    title       varchar(200) not null,
    description varchar(1000),
    status      varchar(20) not null check (status in ('TODO', 'IN_PROGRESS', 'DONE')),
    created_at  timestamp not null default now(),
    category_id bigint references category (id)
);

create index idx_task_status on task (status);
create index idx_task_category_id on task (category_id);
