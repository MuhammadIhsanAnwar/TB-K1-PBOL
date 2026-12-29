-- Jalankan sekali melalui Supabase Dashboard > SQL Editor.
-- RPC ini tidak membaca atau mengubah data pengguna.
-- Tujuannya hanya menjalankan query database ringan secara berkala.

create or replace function public.keepalive()
returns text
language sql
security invoker
set search_path = ''
as $$
    select 'ok'::text;
$$;

revoke all on function public.keepalive() from public;
grant execute on function public.keepalive() to anon, authenticated;

notify pgrst, 'reload schema';
