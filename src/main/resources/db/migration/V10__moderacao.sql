create table termo_ofensivo (
    id bigserial primary key,
    termo varchar(80) not null unique
);

create unique index uq_termo_ofensivo_normalizado on termo_ofensivo (lower(termo));

insert into termo_ofensivo (termo) values ('porcaria'), ('idiota'), ('lixo');

create table turma_monitor (
    id bigserial primary key,
    turma_id bigint not null references turma(id) on delete cascade,
    monitor_id bigint not null references usuario(id) on delete cascade,
    constraint uq_turma_monitor unique (turma_id, monitor_id)
);

create index ix_turma_monitor_monitor on turma_monitor (monitor_id);
