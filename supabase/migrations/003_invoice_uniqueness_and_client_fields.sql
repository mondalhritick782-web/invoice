-- Migration 003: Invoice uniqueness and client fields
-- 1. Ensure public.clients has phone and email (email strictly optional)
alter table public.clients add column if not exists phone text not null default '';
alter table public.clients add column if not exists email text not null default '';

-- 2. Create unique index on public.invoices for user_id and lower(trim(invoice_number))
create unique index if not exists invoices_user_id_invoice_number_uniq
on public.invoices (user_id, lower(trim(invoice_number)));

-- 3. Ensure grants on public tables for authenticated role
grant select, insert, update, delete on public.clients, public.invoices, public.communication_events, public.user_profiles to authenticated;
