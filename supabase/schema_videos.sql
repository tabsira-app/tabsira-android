-- TabsiraTube video index. Run once in the Supabase SQL editor.
create table if not exists public.videos (
  video_id      text primary key,
  channel_id    text not null,
  channel_title text,
  title         text not null,
  description   text,
  published_at  timestamptz,
  duration_s    int,
  thumb         text,
  live          boolean default false,
  view_count    bigint default 0,
  fetched_at    timestamptz default now(),
  meta_at       timestamptz
);
create index if not exists videos_channel_idx on public.videos (channel_id, published_at desc);
create index if not exists videos_pub_idx on public.videos (published_at desc);
create index if not exists videos_meta_pending_idx on public.videos (meta_at) where meta_at is null;

-- Arabic-friendly search: trigram on title + description.
create extension if not exists pg_trgm;
create index if not exists videos_title_trgm on public.videos using gin (title gin_trgm_ops);
create index if not exists videos_desc_trgm on public.videos using gin (description gin_trgm_ops);

-- Anonymous read of the catalogue (the app has no auth for browsing).
alter table public.videos enable row level security;
drop policy if exists videos_read on public.videos;
create policy videos_read on public.videos for select using (true);

-- Cheap "what changed" endpoint for the app: newest per channel since a time.
create or replace function public.videos_since(p_since timestamptz, p_limit int default 200)
returns setof public.videos language sql stable as $$
  select * from public.videos where published_at > p_since order by published_at desc limit p_limit;
$$;
