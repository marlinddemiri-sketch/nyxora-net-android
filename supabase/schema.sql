create extension if not exists pgcrypto;

create table public.device_profiles (
    user_id uuid primary key references auth.users(id) on delete cascade,
    display_name text not null default 'NYXORA User',
    manufacturer text not null default 'Unknown',
    model text not null default 'Unknown',
    android_version text not null default 'Unknown',
    invite_code text unique not null default upper(
        encode(gen_random_bytes(5), 'hex')
    ),
    last_seen timestamptz not null default now(),
    sharing_enabled boolean not null default true
);

create table public.friend_requests (
    id uuid primary key default gen_random_uuid(),
    sender uuid not null references auth.users(id) on delete cascade,
    receiver uuid not null references auth.users(id) on delete cascade,
    status text not null default 'pending'
        check (status in ('pending', 'accepted', 'rejected')),
    created_at timestamptz not null default now(),
    unique(sender, receiver),
    check (sender <> receiver)
);

create table public.friendships (
    user_a uuid not null references auth.users(id) on delete cascade,
    user_b uuid not null references auth.users(id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key(user_a, user_b),
    check (user_a < user_b)
);

alter table public.device_profiles enable row level security;
alter table public.friend_requests enable row level security;
alter table public.friendships enable row level security;

create policy "Users manage their own profile"
on public.device_profiles
for all to authenticated
using (user_id = auth.uid())
with check (user_id = auth.uid());

create policy "Friends can view shared profiles"
on public.device_profiles
for select to authenticated
using (
    sharing_enabled = true
    and exists (
        select 1 from public.friendships f
        where (f.user_a = auth.uid() and f.user_b = user_id)
           or (f.user_b = auth.uid() and f.user_a = user_id)
    )
);

create policy "Users view their own requests"
on public.friend_requests
for select to authenticated
using (sender = auth.uid() or receiver = auth.uid());

create policy "Users view their friendships"
on public.friendships
for select to authenticated
using (user_a = auth.uid() or user_b = auth.uid());

