create table users (
                       id bigserial primary key,
                       email text not null unique,
                       password_hash text not null,
                       name text not null,
                       role text not null default 'FAN'
);
create table matches
(
    id        text primary key,
    team_a    text not null,
    team_b    text not null,
    sim_state text not null default ''
);
create table balls (
 id bigserial primary key,
 match_id text not null references matches(id),
 seq bigint not null,
 game_no int not null, -- which loop of the demo match
 innings int not null,
 over_no int not null, -- "over" is a reserved word in SQL
 ball_no int not null,
 striker text not null, non_striker text not null, bowler text not null,
 runs_bat int not null,
 extra_type text, -- WIDE, NO_BALL or null
 extra_runs int not null,
 wicket_type text, -- null means no wicket
 total_runs int not null, total_wickets int not null, legal_balls int not
null,
 commentary text not null,
 unique (match_id, seq)
);
create index on balls (match_id, game_no, innings, over_no);
create table predictions (
                             id bigserial primary key,
                             user_id bigint not null references users(id),
                             match_id text not null references matches(id),
                             game_no int not null, innings int not null, over_no int not null,
                             bucket int not null, -- 0 = "0-5", 1 = "6-10", 2 = "11+"
                             points int, -- null until the over ends
                             unique (user_id, match_id, game_no, innings, over_no)
);
create table chat_messages (
                               id bigserial primary key,
                               match_id text not null references matches(id),
                               user_id bigint not null references users(id),
                               text text not null,
                               created_at timestamptz not null default now()
);
insert into matches (id, team_a, team_b) values ('demo', 'Mumbai Mavericks',
                                                 'Delhi Dynamos');
