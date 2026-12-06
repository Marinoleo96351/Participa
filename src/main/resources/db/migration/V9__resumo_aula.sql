create table resumo_aula (
    id bigserial primary key,
    aula_id bigint not null unique references aula(id),
    gerado_em timestamptz not null default now(),
    email_enviado_em timestamptz
);