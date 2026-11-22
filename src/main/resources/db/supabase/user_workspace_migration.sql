-- Jalankan sekali di Supabase SQL Editor setelah online_schema.sql.
-- Seluruh input aplikasi tersimpan sebagai payload per user pada umkm_workspaces.
-- Tidak ada data antar akun yang dapat dibaca/ditulis karena RLS di bawah.

create table if not exists public.umkm_workspaces (
    user_id uuid primary key references auth.users(id) on delete cascade,
    payload jsonb not null default '{}'::jsonb,
    updated_at timestamptz not null default now()
);

alter table public.umkm_workspaces enable row level security;
drop policy if exists "workspace_user_only" on public.umkm_workspaces;
create policy "workspace_user_only" on public.umkm_workspaces
    for all to authenticated
    using (user_id = (select auth.uid()) and (select public.is_active_user()))
    with check (user_id = (select auth.uid()) and (select public.is_active_user()));
grant select, insert, update on public.umkm_workspaces to authenticated;

-- Struktur JSON yang disimpan aplikasi:
-- payload.transactions: pemasukan, penjualan (dengan HPP/jumlah), dan pengeluaran.
-- payload.products: produk, biaya produksi, jumlah produksi, harga jual, stok.
-- payload.simulation dan payload.cashFlow: asumsi pengguna.
-- Kolom user_id selalu diisi dari JWT pengguna oleh aplikasi, bukan input form.
