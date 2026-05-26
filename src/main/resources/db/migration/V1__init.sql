-- concat_ws is only immutable on text arguments: https://stackoverflow.com/a/54384767
create or replace function immutable_concat_ws(text, variadic text[])
returns text as 'select array_to_string($2, $1)' language sql immutable parallel safe;

create table program (
    program_id text not null,
    program_name text not null,
    version bigint not null,
    create_time timestamptz not null,
    update_time timestamptz not null,
    display_name text,
    primary key (program_id),
    unique (program_name)
);

create table program_title (
    program_id text not null,
    ord int not null,
    title_type text not null,
    title_language text not null,
    title_text text not null,
    primary key (program_id, ord),
    foreign key (program_id) references program (program_id) on delete cascade
);

create table program_description (
    program_id text not null,
    ord int not null,
    description_type text not null,
    description_language text not null,
    description_text text not null,
    primary key (program_id, ord),
    foreign key (program_id) references program (program_id) on delete cascade
);

create table program_cast_member (
    program_id text not null,
    ord int not null,
    cast_role text not null,
    full_name text not null,
    character_name text not null,
    primary key (program_id, ord),
    foreign key (program_id) references program (program_id) on delete cascade
);

create table program_crew_member (
    program_id text not null,
    ord int not null,
    crew_role text not null,
    full_name text not null,
    primary key (program_id, ord),
    foreign key (program_id) references program (program_id) on delete cascade
);
