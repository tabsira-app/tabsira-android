-- View counter read path. Run in the Supabase SQL editor of drdjsxuvhdquvldqdrbe.
-- Needed because the app's public (publishable) key is rejected on public.video_views (42501)
-- and the video_views() RPC no longer exists.

grant select on public.video_views to anon;

-- One cheap request returns every count, which is what Views.sync() expects.
create or replace function public.video_views()
returns table (video_id text, view_count bigint)
language sql stable security definer as $$
  select v.video_id, v.view_count from public.video_views v;
$$;
grant execute on function public.video_views() to anon;
