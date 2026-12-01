alter table usuario
    add column aceite_termo_em timestamptz,
    add column orientacao_vista_em timestamptz;

create table participacao_agregada (
    turma_id bigint primary key references turma(id) on delete cascade,
    total_duvidas integer not null,
    total_apoios integer not null,
    total_respostas integer not null,
    gravada_em timestamptz not null default now()
);
