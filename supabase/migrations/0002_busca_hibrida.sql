-- VacinAI F1 (frente RAG): busca híbrida = cosseno (pgvector) + full-text 'portuguese', fundidos por RRF.
-- security invoker: roda com as permissões de quem chama (anon) e respeita a RLS de public.chunks.

create or replace function public.match_chunks_hybrid(
  query_embedding vector(768),
  query_text text,
  match_count int
)
returns table (
  id text,
  documento_id text,
  versao text,
  secao_id text,
  secao_titulo text,
  pagina_ini int,
  pagina_fim int,
  vacina_slug text,
  campo text,
  texto text,
  similaridade double precision,
  rank_texto double precision,
  score double precision
)
language sql
stable
security invoker
set search_path = public, extensions
as $$
  with params as (
    select
      greatest(coalesce(match_count, 20), 1) as n,
      60 as rrf_k,
      -- Pergunta em linguagem natural: OU entre os termos (plainto_tsquery faria E e quase nunca casaria).
      nullif(replace(plainto_tsquery('portuguese', coalesce(query_text, ''))::text, ' & ', ' | '), '') as q_texto
  ),
  consulta as (
    -- Cast direto (sem to_tsquery) para não reaplicar o stemming nos lexemas já normalizados.
    select p.n, p.rrf_k, p.q_texto::tsquery as q
    from params p
  ),
  vetor as (
    select c.id,
           1 - (c.embedding <=> query_embedding) as similaridade,
           row_number() over (order by c.embedding <=> query_embedding) as pos
    from public.chunks c
    where c.embedding is not null
    order by c.embedding <=> query_embedding
    limit (select n * 2 from consulta)
  ),
  texto as (
    select c.id,
           ts_rank(c.tsv, k.q) as rank_texto,
           row_number() over (order by ts_rank(c.tsv, k.q) desc) as pos
    from public.chunks c, consulta k
    where k.q is not null and c.tsv @@ k.q
    order by ts_rank(c.tsv, k.q) desc
    limit (select n * 2 from consulta)
  ),
  fundido as (
    select coalesce(v.id, t.id) as id,
           v.similaridade,
           t.rank_texto,
           coalesce(1.0 / ((select rrf_k from consulta) + v.pos), 0)
             + coalesce(1.0 / ((select rrf_k from consulta) + t.pos), 0) as score
    from vetor v
    full outer join texto t on t.id = v.id
  )
  select c.id, c.documento_id, c.versao, c.secao_id, c.secao_titulo, c.pagina_ini, c.pagina_fim,
         c.vacina_slug, c.campo, c.texto,
         f.similaridade::double precision,
         f.rank_texto::double precision,
         f.score::double precision
  from fundido f
  join public.chunks c on c.id = f.id
  order by f.score desc, f.similaridade desc nulls last
  limit (select n from consulta);
$$;

revoke all on function public.match_chunks_hybrid(vector, text, int) from public;
grant execute on function public.match_chunks_hybrid(vector, text, int) to anon, authenticated;
