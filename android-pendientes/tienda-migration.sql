create table public.amp_compras_tienda (
 id uuid primary key default gen_random_uuid(),
 fecha date not null,
 producto text not null check (length(btrim(producto)) between 1 and 500),
 creado_en timestamptz not null default now(),
 completado_en timestamptz
);
create index amp_compras_tienda_fecha_idx on public.amp_compras_tienda (fecha, creado_en, id);
alter table public.amp_compras_tienda enable row level security;
revoke all on public.amp_compras_tienda from public, anon, authenticated;
grant select, insert, update, delete on public.amp_compras_tienda to authenticated;
create policy amp_compras_tienda_admin on public.amp_compras_tienda for all to authenticated
 using ((select public.soy_administrador()) is true)
 with check ((select public.soy_administrador()) is true);
