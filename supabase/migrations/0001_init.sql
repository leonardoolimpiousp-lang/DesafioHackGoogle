-- VacinAI F0: schema base. Mudanças posteriores vão em novas migrations (0002_...).
create extension if not exists vector;

create table if not exists public.chunks (
  id text primary key,
  documento_id text not null,
  versao text not null,
  secao_id text not null,
  secao_titulo text not null,
  pagina_ini int not null,
  pagina_fim int not null,
  vacina_slug text,
  campo text,
  texto text not null,
  embedding vector(768),
  tsv tsvector generated always as (to_tsvector('portuguese', secao_titulo || ' ' || texto)) stored
);

create index if not exists chunks_embedding_idx on public.chunks using hnsw (embedding vector_cosine_ops);
create index if not exists chunks_tsv_idx on public.chunks using gin (tsv);

alter table public.chunks enable row level security;
create policy "chunks leitura publica" on public.chunks for select to anon, authenticated using (true);
-- Escrita só pelo script de ingestão local (service_role ignora RLS). Nada de service_role no front.

create table if not exists public.feedback (
  id bigint generated always as identity primary key,
  criado_em timestamptz not null default now(),
  util boolean not null,
  motivo text check (char_length(motivo) <= 500),
  pergunta_hash text check (char_length(pergunta_hash) <= 128)
);
alter table public.feedback enable row level security;
create policy "feedback insert anonimo" on public.feedback for insert to anon, authenticated with check (true);
-- Sem policy de select: anon não lê feedback.
