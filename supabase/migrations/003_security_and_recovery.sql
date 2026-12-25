-- SakuKu migration 003: Recovery codes (SHA-256 hashed), auth rate limits, and hardened RPCs
-- Apply in Supabase SQL Editor on project sakuku-v2 (cxhtoeqspwjenuhcwwmy)

create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

-- 1. One-time hashed recovery codes stored outside public schema
create table if not exists private.user_recovery_codes (
  user_id uuid primary key references auth.users(id) on delete cascade,
  code_hash text not null check (code_hash ~ '^[0-9a-f]{64}$'),
  created_at timestamptz not null default now(),
  used_at timestamptz
);

revoke all on table private.user_recovery_codes from public, anon, authenticated;

-- 2. Fixed-window auth rate-limit counters (keys are SHA-256 hashes of IP / username)
create table if not exists private.auth_rate_limits (
  key text primary key,
  attempts int not null default 1 check (attempts >= 1),
  window_start timestamptz not null default now()
);

revoke all on table private.auth_rate_limits from public, anon, authenticated;

-- 3. Authenticated user RPCs: manage own recovery code without exposing hash via profiles SELECT *
create or replace function public.set_my_recovery_code(p_hash text)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
begin
  if v_uid is null then
    raise exception 'Authentication required' using errcode = '28000';
  end if;
  if p_hash is null or p_hash !~ '^[0-9a-f]{64}$' then
    raise exception 'Invalid recovery code hash' using errcode = '22023';
  end if;

  insert into private.user_recovery_codes (user_id, code_hash, created_at, used_at)
  values (v_uid, p_hash, now(), null)
  on conflict (user_id) do update
    set code_hash = excluded.code_hash,
        created_at = now(),
        used_at = null;
  return true;
end;
$$;

revoke all on function public.set_my_recovery_code(text) from public, anon;
grant execute on function public.set_my_recovery_code(text) to authenticated;

create or replace function public.has_my_recovery_code()
returns boolean
language sql
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from private.user_recovery_codes
    where user_id = auth.uid()
      and used_at is null
  );
$$;

revoke all on function public.has_my_recovery_code() from public, anon;
grant execute on function public.has_my_recovery_code() to authenticated;

-- 4. Service-role-only RPCs used by auth-username Edge Function
create or replace function public.consume_auth_rate_limit(
  p_key text,
  p_max_attempts int default 8,
  p_window_seconds int default 900
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_now timestamptz := now();
  v_window interval := make_interval(secs => greatest(p_window_seconds, 60));
  v_attempts int;
  v_start timestamptz;
begin
  if p_key is null or char_length(p_key) < 8 then
    return false;
  end if;

  -- Opportunistic cleanup of stale entries older than 24h
  delete from private.auth_rate_limits where window_start < v_now - interval '24 hours';

  select attempts, window_start
    into v_attempts, v_start
    from private.auth_rate_limits
   where key = p_key
     for update;

  if not found or v_start < v_now - v_window then
    insert into private.auth_rate_limits (key, attempts, window_start)
    values (p_key, 1, v_now)
    on conflict (key) do update
      set attempts = 1,
          window_start = v_now;
    return true;
  end if;

  if v_attempts >= p_max_attempts then
    return false;
  end if;

  update private.auth_rate_limits
     set attempts = v_attempts + 1
   where key = p_key;
  return true;
end;
$$;

revoke all on function public.consume_auth_rate_limit(text, int, int) from public, anon, authenticated;
grant execute on function public.consume_auth_rate_limit(text, int, int) to service_role;

create or replace function public.store_recovery_code_for_user(p_user_id uuid, p_hash text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if p_user_id is null or p_hash is null or p_hash !~ '^[0-9a-f]{64}$' then
    raise exception 'Invalid recovery code parameters' using errcode = '22023';
  end if;

  insert into private.user_recovery_codes (user_id, code_hash, created_at, used_at)
  values (p_user_id, p_hash, now(), null)
  on conflict (user_id) do update
    set code_hash = excluded.code_hash,
        created_at = now(),
        used_at = null;
end;
$$;

revoke all on function public.store_recovery_code_for_user(uuid, text) from public, anon, authenticated;
grant execute on function public.store_recovery_code_for_user(uuid, text) to service_role;

create or replace function public.get_recovery_code_for_user(p_user_id uuid)
returns text
language sql
security definer
set search_path = ''
as $$
  select code_hash
  from private.user_recovery_codes
  where user_id = p_user_id
    and used_at is null
  limit 1;
$$;

revoke all on function public.get_recovery_code_for_user(uuid) from public, anon, authenticated;
grant execute on function public.get_recovery_code_for_user(uuid) to service_role;

create or replace function public.clear_recovery_code_for_user(p_user_id uuid)
returns void
language sql
security definer
set search_path = ''
as $$
  update private.user_recovery_codes
     set used_at = now()
   where user_id = p_user_id;
$$;

revoke all on function public.clear_recovery_code_for_user(uuid) from public, anon, authenticated;
grant execute on function public.clear_recovery_code_for_user(uuid) to service_role;
