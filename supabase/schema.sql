create table public.teams (
  id uuid primary key default gen_random_uuid(),
  owner uuid not null default auth.uid() references auth.users on delete cascade,
  name text not null check (char_length(name) between 1 and 40),
  players jsonb not null default '[]' check (pg_column_size(players) < 5000),
  created_at timestamptz not null default now()
);
create table public.tournaments (
  id uuid primary key default gen_random_uuid(),
  owner uuid not null default auth.uid() references auth.users on delete cascade,
  name text not null check (char_length(name) between 1 and 60),
  created_at timestamptz not null default now()
);
create table public.matches (
  id uuid primary key,
  owner uuid not null default auth.uid() references auth.users on delete cascade,
  tournament_id uuid references public.tournaments on delete set null,
  data jsonb not null check (pg_column_size(data) < 200000),
  finished boolean not null default false,
  updated_at timestamptz not null default now()
);
create table public.posts (
  id uuid primary key default gen_random_uuid(),
  owner uuid not null default auth.uid() references auth.users on delete cascade,
  kind text not null check (char_length(kind) < 20),
  title text not null check (char_length(title) between 1 and 80),
  body text not null check (char_length(body) <= 500),
  contact text not null check (char_length(contact) <= 40),
  hidden boolean not null default false,
  created_at timestamptz not null default now()
);
create table public.reports (
  post_id uuid not null references public.posts on delete cascade,
  reporter uuid not null default auth.uid() references auth.users on delete cascade,
  primary key (post_id, reporter)
);

alter table public.teams enable row level security;
alter table public.tournaments enable row level security;
alter table public.matches enable row level security;
alter table public.posts enable row level security;
alter table public.reports enable row level security;

create policy read_teams on public.teams for select using (true);
create policy own_teams on public.teams for all to authenticated using (owner = auth.uid()) with check (owner = auth.uid());
create policy read_tour on public.tournaments for select using (true);
create policy own_tour on public.tournaments for all to authenticated using (owner = auth.uid()) with check (owner = auth.uid());
create policy read_matches on public.matches for select using (true);
create policy own_matches on public.matches for all to authenticated using (owner = auth.uid())
  with check (owner = auth.uid() and (tournament_id is null or exists
    (select 1 from public.tournaments t where t.id = tournament_id and t.owner = auth.uid())));
create policy read_posts on public.posts for select using (not hidden or owner = auth.uid());
create policy add_posts on public.posts for insert to authenticated with check (owner = auth.uid() and not hidden);
create policy del_posts on public.posts for delete to authenticated using (owner = auth.uid());
create policy add_reports on public.reports for insert to authenticated with check (reporter = auth.uid());

grant usage on schema public to anon, authenticated;
grant select on public.teams, public.tournaments, public.matches, public.posts to anon, authenticated;
grant insert, update, delete on public.teams, public.tournaments, public.matches to authenticated;
grant insert, delete on public.posts to authenticated;
grant insert on public.reports to authenticated;

-- তিনজন রিপোর্ট করলে পোস্ট লুকিয়ে যাবে
create function public.hide_reported() returns trigger language plpgsql security definer set search_path = '' as $$
begin
  if (select count(*) from public.reports where post_id = new.post_id) >= 3 then
    update public.posts set hidden = true where id = new.post_id;
  end if;
  return new;
end $$;
create trigger on_report after insert on public.reports for each row execute function public.hide_reported();

create function public.delete_account() returns void language sql security definer set search_path = '' as $$
  delete from auth.users where id = auth.uid();
$$;
revoke execute on function public.delete_account() from public, anon;
grant execute on function public.delete_account() to authenticated;

alter publication supabase_realtime add table public.matches;
