alter table public.amp_notas add column if not exists color_argb integer not null default -5720 check (color_argb between -16777216 and -1);
