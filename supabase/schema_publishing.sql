-- Publishing: user channels, uploads awaiting review, owner review actions.
-- Run after schema_videos.sql. Ids are Google `sub` values (stable per account).

create table if not exists public.profiles (
  user_id     text primary key,          -- Google sub
  email       text,
  name        text,
  avatar      text,
  is_owner    boolean default false,
  created_at  timestamptz default now()
);

create table if not exists public.user_channels (
  channel_id  text primary key,
  user_id     text not null references public.profiles(user_id) on delete cascade,
  name        text not null,
  handle      text,
  avatar_url  text,
  created_at  timestamptz default now(),
  unique (user_id)
);

create table if not exists public.uploads (
  upload_id    uuid primary key default gen_random_uuid(),
  user_id      text not null references public.profiles(user_id) on delete cascade,
  channel_id   text references public.user_channels(channel_id) on delete cascade,
  title        text not null,
  description  text,
  thumb_url    text,
  video_url    text not null,
  is_short     boolean default false,
  duration_s   int,
  status       text not null default 'pending',   -- pending | approved | rejected
  reject_reason text,
  reviewed_by  text,
  reviewed_at  timestamptz,
  created_at   timestamptz default now()
);
create index if not exists uploads_status_idx on public.uploads (status, created_at);
create index if not exists uploads_channel_idx on public.uploads (channel_id, created_at desc);

-- Owner emails are recognised on first sign-in; keep the list in one place.
create or replace function public.is_owner_email(p_email text) returns boolean language sql immutable as $$
  select lower(p_email) in (
    'yousseformer.8080@gmail.com','yousseformer.6060@gmail.com',
    'yousseformer.1010@gmail.com','yousseformer.8181@gmail.com');
$$;

-- Upsert the signed-in profile and flag owners.
create or replace function public.register_profile(p_sub text, p_email text, p_name text, p_avatar text)
returns public.profiles language plpgsql security definer as $$
declare r public.profiles;
begin
  insert into public.profiles(user_id, email, name, avatar, is_owner)
  values (p_sub, p_email, p_name, p_avatar, public.is_owner_email(p_email))
  on conflict (user_id) do update
    set email = excluded.email, name = excluded.name, avatar = excluded.avatar,
        is_owner = public.is_owner_email(excluded.email)
  returning * into r;
  return r;
end $$;

-- Approved uploads only, for the public feed.
create or replace function public.approved_uploads(p_limit int default 100)
returns setof public.uploads language sql stable as $$
  select * from public.uploads where status = 'approved' order by created_at desc limit p_limit;
$$;

alter table public.profiles enable row level security;
alter table public.user_channels enable row level security;
alter table public.uploads enable row level security;

drop policy if exists profiles_self on public.profiles;
create policy profiles_self on public.profiles for select using (true);

drop policy if exists channels_read on public.user_channels;
create policy channels_read on public.user_channels for select using (true);

drop policy if exists uploads_read_approved on public.uploads;
create policy uploads_read_approved on public.uploads for select using (status = 'approved');

-- NOTE: writes go through the service role (server side) until per-user auth tokens are wired.
