-- Jalankan sekali melalui Supabase Dashboard > SQL Editor.
-- Fungsi menjalankan pembacaan ringan pada tabel users tanpa mengembalikan
-- atau mengubah data pengguna. SECURITY DEFINER diperlukan karena anon
-- tidak memiliki izin SELECT langsung pada tabel users (yang dilindungi RLS).

create or replace function public.keepalive()
returns text
language plpgsql
security definer
set search_path = ''
as $$
begin
    perform 1
    from public.users
    limit 1;

    return 'ok';
end;
$$;

revoke all on function public.keepalive() from public;
grant execute on function public.keepalive() to anon, authenticated;

notify pgrst, 'reload schema';
