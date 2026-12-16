-- =====================================================================
-- normalized_3nf_migration.sql
-- Normalisasi skema database Warung Aju ke Third Normal Form (3NF).
-- Aman dijalankan ulang (idempoten) di Supabase Dashboard -> SQL Editor
-- setelah online_schema.sql.
-- =====================================================================

create extension if not exists pgcrypto;

-- 1. Tabel Kategori Transaksi (menghilangkan redundansi teks kategori & jenis)
create table if not exists public.kategori_transaksi (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.users (id) on delete cascade,
    nama text not null check (btrim(nama) <> ''),
    jenis text not null check (jenis in ('Pemasukan', 'Pengeluaran')),
    created_at timestamptz not null default now()
);

create unique index if not exists kategori_transaksi_user_jenis_nama_uidx
    on public.kategori_transaksi (user_id, jenis, lower(btrim(nama)));

-- 2. Tabel Produk (master produk & HPP per unit; margin dihitung dinamis)
create table if not exists public.produk (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.users (id) on delete cascade,
    nama text not null check (btrim(nama) <> ''),
    hpp numeric(15, 2) not null check (hpp >= 0),
    harga_jual numeric(15, 2) not null check (harga_jual > 0),
    stok integer not null default 0 check (stok >= 0),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create unique index if not exists produk_user_nama_uidx
    on public.produk (user_id, lower(btrim(nama)));

-- 3. Tabel Transaksi (header transaksi pemasukan / penjualan)
--    Nominal penjualan produk diturunkan dari detail_transaksi agar tidak ada
--    duplikasi / ketergantungan transitif; nominal_manual hanya untuk pemasukan non-produk.
create table if not exists public.transaksi (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.users (id) on delete cascade,
    kategori_id uuid not null references public.kategori_transaksi (id) on delete restrict,
    tanggal date not null,
    nominal_manual numeric(15, 2) check (nominal_manual is null or nominal_manual > 0),
    keterangan text not null default '',
    created_at timestamptz not null default now()
);

create index if not exists transaksi_user_tanggal_idx
    on public.transaksi (user_id, tanggal);

-- 4. Tabel Detail Transaksi (item penjualan produk terkait transaksi)
--    Menyimpan snapshot harga_jual_satuan dan hpp_satuan saat transaksi terjadi.
--    Subtotal dan total HPP tidak disimpan sebagai kolom manual (3NF).
create table if not exists public.detail_transaksi (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.users (id) on delete cascade,
    transaksi_id uuid not null references public.transaksi (id) on delete cascade,
    produk_id uuid not null references public.produk (id) on delete restrict,
    jumlah integer not null check (jumlah > 0),
    harga_jual_satuan numeric(18, 4) not null check (harga_jual_satuan > 0),
    hpp_satuan numeric(18, 4) not null check (hpp_satuan >= 0)
);

create index if not exists detail_transaksi_transaksi_idx
    on public.detail_transaksi (transaksi_id);
create index if not exists detail_transaksi_produk_idx
    on public.detail_transaksi (produk_id);

-- 5. Tabel Pengeluaran (entitas biaya/pengeluaran terpisah dari penjualan produk)
create table if not exists public.pengeluaran (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.users (id) on delete cascade,
    kategori_id uuid not null references public.kategori_transaksi (id) on delete restrict,
    tanggal date not null,
    nominal numeric(15, 2) not null check (nominal > 0),
    keterangan text not null default '',
    created_at timestamptz not null default now()
);

create index if not exists pengeluaran_user_tanggal_idx
    on public.pengeluaran (user_id, tanggal);

-- 6. Tabel Modal Awal Bulanan (Manajemen Kas per Bulan & Tahun)
--    Saldo kas bulanan tidak disimpan sebagai kolom statis, melainkan dihitung dari:
--    (modal_awal + total_pemasukan_transaksi) - total_pengeluaran.
create table if not exists public.modal_awal_bulanan (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.users (id) on delete cascade,
    tahun integer not null check (tahun between 2000 and 2100),
    bulan integer not null check (bulan between 1 and 12),
    nominal numeric(15, 2) not null check (nominal >= 0),
    keterangan text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint modal_awal_bulanan_user_periode_key unique (user_id, tahun, bulan)
);

-- 7. Tabel Pengaturan Usaha (menggantikan bagian asumsi simulasi & arus kas pada JSON)
--    Kolom turunan forecast_result sengaja dihapus (3NF: dihitung oleh PrediksiArusKas).
create table if not exists public.pengaturan_usaha (
    user_id uuid primary key references public.users (id) on delete cascade,
    ingredient_price numeric(15, 2) not null default 9000 check (ingredient_price >= 0),
    employee_count integer not null default 2 check (employee_count >= 0),
    salary_per_employee numeric(15, 2) not null default 2500000 check (salary_per_employee >= 0),
    operating_hours numeric(10, 2) not null default 10 check (operating_hours >= 0),
    monthly_sales_target numeric(15, 2) not null default 100 check (monthly_sales_target >= 0),
    selling_price numeric(15, 2) not null default 18000 check (selling_price >= 0),
    starting_balance numeric(15, 2) not null default 0 check (starting_balance >= 0),
    monthly_income numeric(15, 2) not null default 0 check (monthly_income >= 0),
    monthly_expenses numeric(15, 2) not null default 0 check (monthly_expenses >= 0),
    forecast_months integer not null default 0 check (forecast_months >= 0),
    actual_data_imported boolean not null default false,
    updated_at timestamptz not null default now()
);

-- Trigger updated_at
create or replace function public.set_row_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists set_produk_updated_at on public.produk;
create trigger set_produk_updated_at
    before update on public.produk
    for each row execute function public.set_row_updated_at();

drop trigger if exists set_modal_awal_bulanan_updated_at on public.modal_awal_bulanan;
create trigger set_modal_awal_bulanan_updated_at
    before update on public.modal_awal_bulanan
    for each row execute function public.set_row_updated_at();

drop trigger if exists set_pengaturan_usaha_updated_at on public.pengaturan_usaha;
create trigger set_pengaturan_usaha_updated_at
    before update on public.pengaturan_usaha
    for each row execute function public.set_row_updated_at();

-- Views untuk nilai turunan (3NF)
create or replace view public.v_transaksi_ringkas
with (security_invoker = true) as
select
    t.id,
    t.user_id,
    t.tanggal,
    k.id as kategori_id,
    k.nama as kategori,
    d.produk_id,
    p.nama as produk,
    coalesce(d.jumlah, 0) as jumlah,
    coalesce(d.harga_jual_satuan, 0)::numeric(18, 4) as harga_jual_satuan,
    coalesce(d.hpp_satuan, 0)::numeric(18, 4) as hpp_satuan,
    round(coalesce(d.jumlah * d.harga_jual_satuan, t.nominal_manual, 0), 2)::numeric(15, 2) as total_nominal,
    round(coalesce(d.jumlah * d.hpp_satuan, 0), 2)::numeric(15, 2) as total_hpp,
    t.keterangan,
    t.created_at
from public.transaksi t
join public.kategori_transaksi k on k.id = t.kategori_id
left join public.detail_transaksi d on d.transaksi_id = t.id
left join public.produk p on p.id = d.produk_id;

create or replace view public.v_kas_bulanan
with (security_invoker = true) as
with periode as (
    select user_id, tahun, bulan from public.modal_awal_bulanan
    union
    select user_id, extract(year from tanggal)::int as tahun, extract(month from tanggal)::int as bulan
    from public.transaksi
    union
    select user_id, extract(year from tanggal)::int as tahun, extract(month from tanggal)::int as bulan
    from public.pengeluaran
),
pemasukan_agg as (
    select
        user_id,
        extract(year from tanggal)::int as tahun,
        extract(month from tanggal)::int as bulan,
        coalesce(sum(total_nominal), 0)::numeric(15, 2) as total_pemasukan
    from public.v_transaksi_ringkas
    group by user_id, extract(year from tanggal)::int, extract(month from tanggal)::int
),
pengeluaran_agg as (
    select
        user_id,
        extract(year from tanggal)::int as tahun,
        extract(month from tanggal)::int as bulan,
        coalesce(sum(nominal), 0)::numeric(15, 2) as total_pengeluaran
    from public.pengeluaran
    group by user_id, extract(year from tanggal)::int, extract(month from tanggal)::int
)
select
    pr.user_id,
    pr.tahun,
    pr.bulan,
    coalesce(m.nominal, 0)::numeric(15, 2) as modal_awal,
    coalesce(inc.total_pemasukan, 0)::numeric(15, 2) as total_pemasukan,
    coalesce(exp.total_pengeluaran, 0)::numeric(15, 2) as total_pengeluaran,
    (coalesce(m.nominal, 0) + coalesce(inc.total_pemasukan, 0) - coalesce(exp.total_pengeluaran, 0))::numeric(15, 2) as saldo_kas_bulanan,
    coalesce(m.keterangan, '') as keterangan_modal
from periode pr
left join public.modal_awal_bulanan m
    on m.user_id = pr.user_id and m.tahun = pr.tahun and m.bulan = pr.bulan
left join pemasukan_agg inc
    on inc.user_id = pr.user_id and inc.tahun = pr.tahun and inc.bulan = pr.bulan
left join pengeluaran_agg exp
    on exp.user_id = pr.user_id and exp.tahun = pr.tahun and exp.bulan = pr.bulan;

-- Row Level Security (RLS) untuk seluruh tabel baru
alter table public.kategori_transaksi enable row level security;
alter table public.produk enable row level security;
alter table public.transaksi enable row level security;
alter table public.detail_transaksi enable row level security;
alter table public.pengeluaran enable row level security;
alter table public.modal_awal_bulanan enable row level security;
alter table public.pengaturan_usaha enable row level security;

do $$
declare
    tbl text;
begin
    foreach tbl in array array[
        'kategori_transaksi', 'produk', 'transaksi', 'detail_transaksi',
        'pengeluaran', 'modal_awal_bulanan', 'pengaturan_usaha'
    ] loop
        execute format('drop policy if exists "%1$s_user_own" on public.%1$s', tbl);
        execute format(
            'create policy "%1$s_user_own" on public.%1$s for all to authenticated '
            || 'using (user_id = (select auth.uid()) and (select public.is_active_user())) '
            || 'with check (user_id = (select auth.uid()) and (select public.is_active_user()))',
            tbl
        );
        execute format('grant select, insert, update, delete on public.%1$s to authenticated', tbl);
    end loop;
end;
$$;

grant select on public.v_transaksi_ringkas to authenticated;
grant select on public.v_kas_bulanan to authenticated;

-- Helper internal untuk menyimpan snapshot workspace ke tabel 3NF secara atomik
create or replace function public.apply_workspace_3nf(p_user_id uuid, p_payload jsonb)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_item jsonb;
    v_produk_id uuid;
    v_kategori_id uuid;
    v_transaksi_id uuid;
    v_pengeluaran_id uuid;
    v_capital_id uuid;
    v_nama_produk text;
    v_kategori text;
    v_jenis text;
    v_tanggal date;
    v_nominal numeric(15, 2);
    v_hpp numeric(15, 2);
    v_qty integer;
    v_harga_satuan numeric(18, 4);
    v_hpp_satuan numeric(18, 4);
    v_tahun integer;
    v_bulan integer;
    v_sim jsonb;
    v_cf jsonb;
    v_keep_product_ids uuid[] := array[]::uuid[];
    v_keep_capital_ids uuid[] := array[]::uuid[];
begin
    if p_user_id is null then
        raise exception 'User ID tidak valid.';
    end if;

    -- 1. Pengaturan usaha (simulasi + asumsi arus kas tanpa kolom turunan)
    v_sim := coalesce(p_payload -> 'simulation', '{}'::jsonb);
    v_cf := coalesce(p_payload -> 'cashFlow', '{}'::jsonb);

    insert into public.pengaturan_usaha (
        user_id, ingredient_price, employee_count, salary_per_employee,
        operating_hours, monthly_sales_target, selling_price,
        starting_balance, monthly_income, monthly_expenses, forecast_months,
        actual_data_imported
    ) values (
        p_user_id,
        greatest(0, coalesce((v_sim ->> 'ingredientPrice')::numeric, 9000)),
        greatest(0, coalesce((v_sim ->> 'employeeCount')::integer, 2)),
        greatest(0, coalesce((v_sim ->> 'salaryPerEmployee')::numeric, 2500000)),
        greatest(0, coalesce((v_sim ->> 'operatingHours')::numeric, 10)),
        greatest(0, coalesce((v_sim ->> 'monthlySalesTarget')::numeric, 100)),
        greatest(0, coalesce((v_sim ->> 'sellingPrice')::numeric, 18000)),
        greatest(0, coalesce((v_cf ->> 'startingBalance')::numeric, 0)),
        greatest(0, coalesce((v_cf ->> 'monthlyIncome')::numeric, 0)),
        greatest(0, coalesce((v_cf ->> 'monthlyExpenses')::numeric, 0)),
        greatest(0, coalesce((v_cf ->> 'forecastMonths')::integer, 0)),
        coalesce((p_payload ->> 'actualDataImported')::boolean, false)
    )
    on conflict (user_id) do update set
        ingredient_price = excluded.ingredient_price,
        employee_count = excluded.employee_count,
        salary_per_employee = excluded.salary_per_employee,
        operating_hours = excluded.operating_hours,
        monthly_sales_target = excluded.monthly_sales_target,
        selling_price = excluded.selling_price,
        starting_balance = excluded.starting_balance,
        monthly_income = excluded.monthly_income,
        monthly_expenses = excluded.monthly_expenses,
        forecast_months = excluded.forecast_months,
        actual_data_imported = excluded.actual_data_imported;

    -- 2. Produk (upsert berdasarkan id atau nama, lalu hapus yang tidak lagi ada)
    for v_item in select value from jsonb_array_elements(coalesce(p_payload -> 'products', '[]'::jsonb))
    loop
        v_nama_produk := btrim(coalesce(v_item ->> 'name', ''));
        if v_nama_produk = '' then
            continue;
        end if;
        v_produk_id := null;
        if coalesce(v_item ->> 'id', '') ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
            v_produk_id := (v_item ->> 'id')::uuid;
        else
            select id into v_produk_id
            from public.produk
            where user_id = p_user_id and lower(btrim(nama)) = lower(v_nama_produk)
            limit 1;
        end if;

        if v_produk_id is null then
            v_produk_id := gen_random_uuid();
        end if;

        insert into public.produk (id, user_id, nama, hpp, harga_jual, stok)
        values (
            v_produk_id,
            p_user_id,
            v_nama_produk,
            greatest(0, coalesce((v_item ->> 'productionCost')::numeric, 0)),
            greatest(0.01, coalesce((v_item ->> 'sellingPrice')::numeric, 1)),
            greatest(0, coalesce((v_item ->> 'stock')::integer, 0))
        )
        on conflict (id) do update set
            nama = excluded.nama,
            hpp = excluded.hpp,
            harga_jual = excluded.harga_jual,
            stok = excluded.stok;

        v_keep_product_ids := array_append(v_keep_product_ids, v_produk_id);
    end loop;

    -- 3. Sinkronisasi transaksi & pengeluaran (hapus detail_transaksi/transaksi/pengeluaran lama user ini dulu
    --    sebelum menghapus produk yang dihapus user, agar FK restrict tidak gagal)
    delete from public.detail_transaksi where user_id = p_user_id;
    delete from public.transaksi where user_id = p_user_id;
    delete from public.pengeluaran where user_id = p_user_id;

    delete from public.produk
    where user_id = p_user_id
      and not (id = any(v_keep_product_ids));

    for v_item in select value from jsonb_array_elements(coalesce(p_payload -> 'transactions', '[]'::jsonb))
    loop
        if nullif(btrim(coalesce(v_item ->> 'date', '')), '') is null then
            continue;
        end if;
        v_tanggal := (v_item ->> 'date')::date;
        v_jenis := btrim(coalesce(v_item ->> 'type', ''));
        v_kategori := btrim(coalesce(v_item ->> 'category', 'Lainnya'));
        if v_kategori = '' then v_kategori := 'Lainnya'; end if;
        v_nominal := coalesce((v_item ->> 'amount')::numeric, 0);
        if v_nominal <= 0 then
            continue;
        end if;

        if v_jenis not in ('Pemasukan', 'Pengeluaran') then
            continue;
        end if;

        insert into public.kategori_transaksi (user_id, nama, jenis)
        values (p_user_id, v_kategori, v_jenis)
        on conflict (user_id, jenis, lower(btrim(nama))) do nothing;

        select id into v_kategori_id
        from public.kategori_transaksi
        where user_id = p_user_id and jenis = v_jenis and lower(btrim(nama)) = lower(v_kategori)
        limit 1;

        if v_jenis = 'Pengeluaran' then
            v_pengeluaran_id := case
                when coalesce(v_item ->> 'id', '') ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
                    then (v_item ->> 'id')::uuid
                else gen_random_uuid()
            end;
            insert into public.pengeluaran (id, user_id, kategori_id, tanggal, nominal, keterangan)
            values (
                v_pengeluaran_id,
                p_user_id,
                v_kategori_id,
                v_tanggal,
                v_nominal,
                btrim(coalesce(v_item ->> 'description', ''))
            );
        else
            v_transaksi_id := case
                when coalesce(v_item ->> 'id', '') ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
                    then (v_item ->> 'id')::uuid
                else gen_random_uuid()
            end;
            v_nama_produk := btrim(coalesce(v_item ->> 'product', ''));
            v_qty := coalesce((v_item ->> 'quantity')::integer, 0);
            v_hpp := greatest(0, coalesce((v_item ->> 'hpp')::numeric, 0));

            v_produk_id := null;
            if coalesce(v_item ->> 'productId', '') ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
                select id into v_produk_id
                from public.produk
                where user_id = p_user_id and id = (v_item ->> 'productId')::uuid
                limit 1;
            end if;
            if v_produk_id is null and v_nama_produk <> '' then
                select id into v_produk_id
                from public.produk
                where user_id = p_user_id and lower(btrim(nama)) = lower(v_nama_produk)
                limit 1;
            end if;

            if v_produk_id is not null and v_qty > 0 then
                v_harga_satuan := greatest(0.0001, round(v_nominal / v_qty, 4));
                v_hpp_satuan := round(v_hpp / v_qty, 4);

                insert into public.transaksi (id, user_id, kategori_id, tanggal, nominal_manual, keterangan)
                values (
                    v_transaksi_id,
                    p_user_id,
                    v_kategori_id,
                    v_tanggal,
                    null,
                    btrim(coalesce(v_item ->> 'description', ''))
                );

                insert into public.detail_transaksi (
                    user_id, transaksi_id, produk_id, jumlah, harga_jual_satuan, hpp_satuan
                ) values (
                    p_user_id, v_transaksi_id, v_produk_id, v_qty, v_harga_satuan, v_hpp_satuan
                );
            else
                insert into public.transaksi (id, user_id, kategori_id, tanggal, nominal_manual, keterangan)
                values (
                    v_transaksi_id,
                    p_user_id,
                    v_kategori_id,
                    v_tanggal,
                    v_nominal,
                    btrim(coalesce(v_item ->> 'description', ''))
                );
            end if;
        end if;
    end loop;

    -- 4. Modal Awal Bulanan
    for v_item in select value from jsonb_array_elements(coalesce(p_payload -> 'monthlyCapitals', '[]'::jsonb))
    loop
        v_tahun := coalesce((v_item ->> 'year')::integer, 0);
        v_bulan := coalesce((v_item ->> 'month')::integer, 0);
        if v_tahun < 2000 or v_tahun > 2100 or v_bulan < 1 or v_bulan > 12 then
            continue;
        end if;

        insert into public.modal_awal_bulanan (id, user_id, tahun, bulan, nominal, keterangan)
        values (
            case
                when coalesce(v_item ->> 'id', '') ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
                    then (v_item ->> 'id')::uuid
                else gen_random_uuid()
            end,
            p_user_id,
            v_tahun,
            v_bulan,
            greatest(0, coalesce((v_item ->> 'amount')::numeric, 0)),
            btrim(coalesce(v_item ->> 'description', ''))
        )
        on conflict (user_id, tahun, bulan) do update set
            nominal = excluded.nominal,
            keterangan = excluded.keterangan
        returning id into v_capital_id;

        v_keep_capital_ids := array_append(v_keep_capital_ids, v_capital_id);
    end loop;

    delete from public.modal_awal_bulanan
    where user_id = p_user_id
      and not (id = any(v_keep_capital_ids));
end;
$$;

-- RPC untuk client: simpan workspace ke tabel-tabel 3NF milik user yang sedang login
create or replace function public.save_workspace_3nf(p_payload jsonb)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
    if auth.uid() is null or not public.is_active_user() then
        raise exception 'Tidak terautentikasi atau akun nonaktif.';
    end if;

    perform public.apply_workspace_3nf(auth.uid(), coalesce(p_payload, '{}'::jsonb));

    -- Pertahankan sinkronisasi ke tabel legacy bila masih ada agar transisi mulus
    if to_regclass('public.umkm_workspaces') is not null then
        insert into public.umkm_workspaces (user_id, payload)
        values (auth.uid(), coalesce(p_payload, '{}'::jsonb))
        on conflict (user_id) do update set payload = excluded.payload;
    end if;
end;
$$;

-- RPC untuk client: muat workspace dari tabel-tabel 3NF (auto-migrasi dari legacy jika belum ada)
create or replace function public.load_workspace_3nf()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_uid uuid := auth.uid();
    v_has_normalized boolean;
    v_legacy jsonb;
    v_products jsonb;
    v_transactions jsonb;
    v_capitals jsonb;
    v_settings jsonb;
    v_sim jsonb;
    v_cf jsonb;
    v_actual boolean := false;
begin
    if v_uid is null or not public.is_active_user() then
        raise exception 'Tidak terautentikasi atau akun nonaktif.';
    end if;

    select (
        exists (select 1 from public.pengaturan_usaha where user_id = v_uid)
        or exists (select 1 from public.produk where user_id = v_uid)
        or exists (select 1 from public.transaksi where user_id = v_uid)
        or exists (select 1 from public.pengeluaran where user_id = v_uid)
        or exists (select 1 from public.modal_awal_bulanan where user_id = v_uid)
    ) into v_has_normalized;

    if not v_has_normalized and to_regclass('public.umkm_workspaces') is not null then
        select payload into v_legacy
        from public.umkm_workspaces
        where user_id = v_uid;

        if v_legacy is not null and v_legacy <> '{}'::jsonb then
            perform public.apply_workspace_3nf(v_uid, v_legacy);
        end if;
    end if;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', p.id::text,
            'name', p.nama,
            'productionCost', p.hpp,
            'sellingPrice', p.harga_jual,
            'stock', p.stok
        ) order by p.created_at, p.nama
    ), '[]'::jsonb)
    into v_products
    from public.produk p
    where p.user_id = v_uid;

    select coalesce(jsonb_agg(row_json order by sort_date, sort_created), '[]'::jsonb)
    into v_transactions
    from (
        select
            t.tanggal as sort_date,
            t.created_at as sort_created,
            jsonb_build_object(
                'id', t.id::text,
                'date', t.tanggal::text,
                'type', 'Pemasukan',
                'categoryId', t.kategori_id::text,
                'category', t.kategori,
                'amount', t.total_nominal,
                'hpp', t.total_hpp,
                'description', t.keterangan,
                'productId', coalesce(t.produk_id::text, ''),
                'product', coalesce(t.produk, ''),
                'quantity', t.jumlah
            ) as row_json
        from public.v_transaksi_ringkas t
        where t.user_id = v_uid

        union all

        select
            e.tanggal as sort_date,
            e.created_at as sort_created,
            jsonb_build_object(
                'id', e.id::text,
                'date', e.tanggal::text,
                'type', 'Pengeluaran',
                'categoryId', e.kategori_id::text,
                'category', k.nama,
                'amount', e.nominal,
                'hpp', 0,
                'description', e.keterangan,
                'productId', '',
                'product', '',
                'quantity', 0
            ) as row_json
        from public.pengeluaran e
        join public.kategori_transaksi k on k.id = e.kategori_id
        where e.user_id = v_uid
    ) combined;

    select coalesce(jsonb_agg(
        jsonb_build_object(
            'id', m.id::text,
            'year', m.tahun,
            'month', m.bulan,
            'amount', m.nominal,
            'description', m.keterangan
        ) order by m.tahun desc, m.bulan desc
    ), '[]'::jsonb)
    into v_capitals
    from public.modal_awal_bulanan m
    where m.user_id = v_uid;

    select
        jsonb_build_object(
            'ingredientPrice', s.ingredient_price,
            'employeeCount', s.employee_count,
            'salaryPerEmployee', s.salary_per_employee,
            'operatingHours', s.operating_hours,
            'monthlySalesTarget', s.monthly_sales_target,
            'sellingPrice', s.selling_price
        ),
        jsonb_build_object(
            'startingBalance', s.starting_balance,
            'monthlyIncome', s.monthly_income,
            'monthlyExpenses', s.monthly_expenses,
            'forecastMonths', s.forecast_months
        ),
        s.actual_data_imported
    into v_sim, v_cf, v_actual
    from public.pengaturan_usaha s
    where s.user_id = v_uid;

    v_settings := jsonb_build_object(
        'products', v_products,
        'transactions', v_transactions,
        'monthlyCapitals', v_capitals,
        'simulation', coalesce(v_sim, jsonb_build_object(
            'ingredientPrice', 9000,
            'employeeCount', 2,
            'salaryPerEmployee', 2500000,
            'operatingHours', 10,
            'monthlySalesTarget', 100,
            'sellingPrice', 18000
        )),
        'cashFlow', coalesce(v_cf, jsonb_build_object(
            'startingBalance', 0,
            'monthlyIncome', 0,
            'monthlyExpenses', 0,
            'forecastMonths', 0
        )),
        'actualDataImported', coalesce(v_actual, false)
    );

    return v_settings;
end;
$$;

revoke all on function public.apply_workspace_3nf(uuid, jsonb) from public, anon, authenticated;
revoke all on function public.save_workspace_3nf(jsonb) from public, anon;
revoke all on function public.load_workspace_3nf() from public, anon;
grant execute on function public.save_workspace_3nf(jsonb) to authenticated;
grant execute on function public.load_workspace_3nf() to authenticated;

-- Migrasi satu kali seluruh data legacy yang sudah ada di umkm_workspaces
do $$
declare
    rec record;
begin
    if to_regclass('public.umkm_workspaces') is not null then
        for rec in
            select w.user_id, w.payload
            from public.umkm_workspaces w
            join public.users u on u.id = w.user_id
            where w.payload is not null and w.payload <> '{}'::jsonb
        loop
            if not exists (select 1 from public.pengaturan_usaha where user_id = rec.user_id)
               and not exists (select 1 from public.produk where user_id = rec.user_id)
               and not exists (select 1 from public.transaksi where user_id = rec.user_id)
               and not exists (select 1 from public.pengeluaran where user_id = rec.user_id) then
                perform public.apply_workspace_3nf(rec.user_id, rec.payload);
            end if;
        end loop;
    end if;
end;
$$;

notify pgrst, 'reload schema';
