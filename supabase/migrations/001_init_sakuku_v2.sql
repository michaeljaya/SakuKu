-- SakuKu V2 Supabase Schema (mirrored from live migration init_sakuku_v2_schema)
-- Project: sakuku-v2 (cxhtoeqspwjenuhcwwmy)

create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

create or replace function private.set_updated_at()
returns trigger
language plpgsql
security invoker
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default '',
  default_kantong text not null default 'Tunai',
  batas_pengeluaran bigint not null default 0 check (batas_pengeluaran >= 0),
  dark_mode boolean not null default false,
  hide_balance boolean not null default false,
  notif_reader_enabled boolean not null default false,
  updated_at timestamptz not null default now()
);

create table if not exists public.transactions (
  id uuid primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  judul text not null check (char_length(judul) between 1 and 120),
  nominal bigint not null check (nominal > 0),
  tipe text not null check (tipe in ('PENGELUARAN', 'PEMASUKAN')),
  kategori text not null,
  kantong text not null,
  tanggal timestamptz not null default now(),
  catatan text,
  is_prioritas boolean not null default false,
  source text not null default 'MANUAL' check (source in ('MANUAL', 'OCR', 'VOICE', 'WIDGET', 'NOTIFICATION')),
  receipt_path text,
  notification_hash text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_transactions_user_tanggal
  on public.transactions (user_id, tanggal desc);

create unique index if not exists idx_transactions_user_notif_hash
  on public.transactions (user_id, notification_hash)
  where notification_hash is not null;

create table if not exists public.transaction_items (
  id uuid primary key,
  transaction_id uuid not null references public.transactions(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  nama text not null,
  qty numeric(10, 2) not null default 1 check (qty > 0),
  harga bigint not null default 0 check (harga >= 0),
  subtotal bigint not null default 0 check (subtotal >= 0),
  created_at timestamptz not null default now()
);

create index if not exists idx_transaction_items_tx_id
  on public.transaction_items (transaction_id);

create index if not exists idx_transaction_items_user_id
  on public.transaction_items (user_id);

-- updated_at triggers
drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function private.set_updated_at();

drop trigger if exists trg_transactions_updated_at on public.transactions;
create trigger trg_transactions_updated_at
  before update on public.transactions
  for each row execute function private.set_updated_at();

-- Auto-create profile row on user signup
create or replace function private.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id, display_name)
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'display_name', '')
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function private.handle_new_user();

-- Row Level Security
alter table public.profiles enable row level security;
alter table public.transactions enable row level security;
alter table public.transaction_items enable row level security;

revoke all on table public.profiles from anon;
revoke all on table public.transactions from anon;
revoke all on table public.transaction_items from anon;

grant select, insert, update, delete on table public.profiles to authenticated;
grant select, insert, update, delete on table public.transactions to authenticated;
grant select, insert, update, delete on table public.transaction_items to authenticated;

create policy "profiles_select_own" on public.profiles
  for select to authenticated using ((select auth.uid()) = id);
create policy "profiles_insert_own" on public.profiles
  for insert to authenticated with check ((select auth.uid()) = id);
create policy "profiles_update_own" on public.profiles
  for update to authenticated using ((select auth.uid()) = id) with check ((select auth.uid()) = id);
create policy "profiles_delete_own" on public.profiles
  for delete to authenticated using ((select auth.uid()) = id);

create policy "transactions_select_own" on public.transactions
  for select to authenticated using ((select auth.uid()) = user_id);
create policy "transactions_insert_own" on public.transactions
  for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "transactions_update_own" on public.transactions
  for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "transactions_delete_own" on public.transactions
  for delete to authenticated using ((select auth.uid()) = user_id);

create policy "tx_items_select_own" on public.transaction_items
  for select to authenticated using ((select auth.uid()) = user_id);
create policy "tx_items_insert_own" on public.transaction_items
  for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "tx_items_update_own" on public.transaction_items
  for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "tx_items_delete_own" on public.transaction_items
  for delete to authenticated using ((select auth.uid()) = user_id);

-- Private storage bucket for receipt images (max 5 MB)
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('receipts', 'receipts', false, 5242880, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do nothing;

create policy "receipts_select_own" on storage.objects
  for select to authenticated
  using (bucket_id = 'receipts' and (storage.foldername(name))[1] = (select auth.uid())::text);

create policy "receipts_insert_own" on storage.objects
  for insert to authenticated
  with check (bucket_id = 'receipts' and (storage.foldername(name))[1] = (select auth.uid())::text);

create policy "receipts_update_own" on storage.objects
  for update to authenticated
  using (bucket_id = 'receipts' and (storage.foldername(name))[1] = (select auth.uid())::text)
  with check (bucket_id = 'receipts' and (storage.foldername(name))[1] = (select auth.uid())::text);

create policy "receipts_delete_own" on storage.objects
  for delete to authenticated
  using (bucket_id = 'receipts' and (storage.foldername(name))[1] = (select auth.uid())::text);
