create table tema (
    id bigserial primary key,
    aula_id bigint not null references aula(id),
    nome varchar(60) not null,
    unique (aula_id, nome)
);

alter table duvida add column tema_id bigint references tema(id);