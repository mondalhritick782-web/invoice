-- Migration: 001_initial_schema.sql
-- Create public.clients, public.invoices, and public.communication_events tables synced with Supabase Auth

create table if not exists public.clients (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    name text not null,
    company text not null,
    email text not null,
    phone text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.invoices (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    client_id uuid not null references public.clients(id) on delete cascade,
    invoice_number text not null,
    amount numeric(10, 2) not null default 0.00,
    currency text not null default 'USD',
    due_date bigint not null,
    status text not null default 'UNPAID',
    notes text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.communication_events (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    invoice_id uuid not null references public.invoices(id) on delete cascade,
    tone text not null,
    subject text not null,
    body text not null,
    sent_at timestamptz not null default now()
);

-- Enable Row Level Security
alter table public.clients enable row level security;
alter table public.invoices enable row level security;
alter table public.communication_events enable row level security;

-- Create RLS policies for clients
create policy "Users can manage their own clients"
    on public.clients
    for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- Create RLS policies for invoices
create policy "Users can manage their own invoices"
    on public.invoices
    for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- Create RLS policies for communication_events
create policy "Users can manage their own communication_events"
    on public.communication_events
    for all
    to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- Grant access permissions to authenticated role
grant select, insert, update, delete on public.clients to authenticated;
grant select, insert, update, delete on public.invoices to authenticated;
grant select, insert, update, delete on public.communication_events to authenticated;
