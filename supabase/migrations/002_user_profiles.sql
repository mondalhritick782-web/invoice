-- Migration: 002_user_profiles.sql
-- Create public.user_profiles table synced with Supabase Auth

create table if not exists public.user_profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    full_name text not null default '',
    business_name text not null default '',
    default_currency text not null default 'INR',
    payment_details text not null default '',
    onboarding_completed boolean not null default false,
    updated_at timestamptz not null default now()
);

-- Enable Row Level Security
alter table public.user_profiles enable row level security;

-- Create RLS policy for user_profiles
create policy "Users can manage their own user profile"
    on public.user_profiles
    for all
    to authenticated
    using ((select auth.uid()) = id)
    with check ((select auth.uid()) = id);

-- Grant access permissions to authenticated role
grant select, insert, update, delete on public.user_profiles to authenticated;
