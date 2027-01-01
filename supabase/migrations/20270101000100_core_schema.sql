-- ALE Leave production backend foundation.
-- Apply with: supabase db push
create extension if not exists pgcrypto;

create type public.app_role as enum ('user', 'moderator', 'admin', 'owner');
create type public.room_member_role as enum ('listener', 'speaker', 'host', 'moderator');
create type public.room_status as enum ('open', 'closed');
create type public.report_status as enum ('pending', 'reviewing', 'resolved', 'dismissed');

create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text not null unique check (char_length(username) between 3 and 24),
  display_name text not null default 'مستخدم',
  avatar_url text,
  bio text not null default '' check (char_length(bio) <= 240),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.user_roles (
  user_id uuid not null references auth.users(id) on delete cascade,
  role public.app_role not null default 'user',
  granted_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  primary key (user_id, role)
);

create table public.rooms (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(name) between 2 and 60),
  topic text not null default '' check (char_length(topic) <= 180),
  host_id uuid not null references auth.users(id),
  seat_count integer not null check (seat_count in (5,10,15,20,25,30)),
  is_locked boolean not null default false,
  password_hash text,
  status public.room_status not null default 'open',
  system_enabled boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check ((is_locked and password_hash is not null) or (not is_locked and password_hash is null))
);

create table public.room_members (
  room_id uuid not null references public.rooms(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role public.room_member_role not null default 'listener',
  joined_at timestamptz not null default now(),
  primary key (room_id, user_id)
);

create table public.room_seats (
  room_id uuid not null references public.rooms(id) on delete cascade,
  seat_number integer not null check (seat_number between 1 and 30),
  user_id uuid references auth.users(id) on delete set null,
  reserved_at timestamptz,
  primary key (room_id, seat_number),
  unique (room_id, user_id)
);

create table public.messages (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.rooms(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete cascade,
  body text not null check (char_length(body) between 1 and 1000),
  created_at timestamptz not null default now()
);

create table public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references auth.users(id) on delete cascade,
  reported_user_id uuid references auth.users(id) on delete set null,
  room_id uuid references public.rooms(id) on delete set null,
  reason text not null check (reason in ('harassment','inappropriate_content','impersonation','spam','technical_issue','other')),
  details text not null default '' check (char_length(details) <= 1500),
  status public.report_status not null default 'pending',
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  created_at timestamptz not null default now()
);

create table public.user_blocks (
  blocker_id uuid not null references auth.users(id) on delete cascade,
  blocked_id uuid not null references auth.users(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  check (blocker_id <> blocked_id)
);

create table public.follows (
  follower_id uuid not null references auth.users(id) on delete cascade,
  followed_id uuid not null references auth.users(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (follower_id, followed_id),
  check (follower_id <> followed_id)
);

create table public.friend_requests (
  id uuid primary key default gen_random_uuid(),
  sender_id uuid not null references auth.users(id) on delete cascade,
  receiver_id uuid not null references auth.users(id) on delete cascade,
  status text not null default 'pending' check (status in ('pending','accepted','declined','cancelled')),
  created_at timestamptz not null default now(),
  unique (sender_id, receiver_id),
  check (sender_id <> receiver_id)
);

create table public.community_events (
  id uuid primary key default gen_random_uuid(),
  room_id uuid references public.rooms(id) on delete cascade,
  created_by uuid not null references auth.users(id),
  title text not null check (char_length(title) between 3 and 80),
  description text not null default '' check (char_length(description) <= 1000),
  starts_at timestamptz not null,
  created_at timestamptz not null default now()
);

create table public.system_settings (
  key text primary key,
  value jsonb not null default '{}'::jsonb,
  updated_by uuid references auth.users(id),
  updated_at timestamptz not null default now()
);

create index rooms_status_created_idx on public.rooms(status, created_at desc);
create index room_members_user_idx on public.room_members(user_id);
create index messages_room_created_idx on public.messages(room_id, created_at desc);
create index reports_status_created_idx on public.reports(status, created_at desc);
create index events_starts_idx on public.community_events(starts_at);

create or replace function public.has_role(_user_id uuid, _roles public.app_role[])
returns boolean language sql stable security definer set search_path = public
as $$
  select exists(select 1 from public.user_roles where user_id = _user_id and role = any(_roles));
$$;

create or replace function public.is_room_member(_room_id uuid)
returns boolean language sql stable security definer set search_path = public
as $$
  select exists(select 1 from public.room_members where room_id = _room_id and user_id = auth.uid());
$$;

create or replace function public.bootstrap_profile()
returns trigger language plpgsql security definer set search_path = public
as $$
declare
  base_name text;
begin
  base_name := coalesce(nullif(new.raw_user_meta_data->>'username',''), 'user_' || substr(new.id::text,1,8));
  insert into public.profiles(id, username, display_name)
  values(new.id, base_name, coalesce(nullif(new.raw_user_meta_data->>'display_name',''), 'مستخدم'))
  on conflict (id) do nothing;
  insert into public.user_roles(user_id, role) values(new.id, 'user') on conflict do nothing;
  return new;
end;
$$;

create trigger on_auth_user_created after insert on auth.users
for each row execute procedure public.bootstrap_profile();

alter table public.profiles enable row level security;
alter table public.user_roles enable row level security;
alter table public.rooms enable row level security;
alter table public.room_members enable row level security;
alter table public.room_seats enable row level security;
alter table public.messages enable row level security;
alter table public.reports enable row level security;
alter table public.user_blocks enable row level security;
alter table public.follows enable row level security;
alter table public.friend_requests enable row level security;
alter table public.community_events enable row level security;
alter table public.system_settings enable row level security;

create policy "Profiles visible to signed-in users" on public.profiles for select to authenticated using (true);
create policy "Users update own profile" on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());
create policy "Roles readable by self or admins" on public.user_roles for select to authenticated using (user_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin']::public.app_role[]));

create policy "Open rooms visible to signed-in users" on public.rooms for select to authenticated using (status = 'open' or host_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[]));
create policy "Signed-in users create rooms" on public.rooms for insert to authenticated with check (host_id = auth.uid());
create policy "Host or staff update rooms" on public.rooms for update to authenticated using (host_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[])) with check (host_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[]));
create policy "Host or staff delete rooms" on public.rooms for delete to authenticated using (host_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin']::public.app_role[]));

create policy "Members visible to room members" on public.room_members for select to authenticated using (public.is_room_member(room_id) or user_id = auth.uid() or exists(select 1 from public.rooms r where r.id = room_id and r.host_id = auth.uid()));
create policy "Users join as listeners" on public.room_members for insert to authenticated with check (user_id = auth.uid() and role = 'listener');
create policy "Users leave or staff manage membership" on public.room_members for delete to authenticated using (user_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[]) or exists(select 1 from public.rooms r where r.id = room_id and r.host_id = auth.uid()));
create policy "Room seats visible to signed-in users" on public.room_seats for select to authenticated using (true);
create policy "Room members reserve own seat" on public.room_seats for update to authenticated using (public.is_room_member(room_id)) with check (public.is_room_member(room_id) and (user_id is null or user_id = auth.uid()));
create policy "Room host initializes seats" on public.room_seats for insert to authenticated with check (exists(select 1 from public.rooms r where r.id = room_id and r.host_id = auth.uid()));

create policy "Room messages visible to members" on public.messages for select to authenticated using (public.is_room_member(room_id));
create policy "Members send own messages" on public.messages for insert to authenticated with check (sender_id = auth.uid() and public.is_room_member(room_id) and not exists(select 1 from public.user_blocks b where b.blocker_id = sender_id and b.blocked_id in (select rm.user_id from public.room_members rm where rm.room_id = room_id)));

create policy "Users create reports" on public.reports for insert to authenticated with check (reporter_id = auth.uid());
create policy "Reporter or moderators read reports" on public.reports for select to authenticated using (reporter_id = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[]));
create policy "Moderators update reports" on public.reports for update to authenticated using (public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[])) with check (public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[]));

create policy "Users manage own blocks" on public.user_blocks for all to authenticated using (blocker_id = auth.uid()) with check (blocker_id = auth.uid());
create policy "Follows visible to signed-in users" on public.follows for select to authenticated using (true);
create policy "Users follow as self" on public.follows for insert to authenticated with check (follower_id = auth.uid());
create policy "Users unfollow as self" on public.follows for delete to authenticated using (follower_id = auth.uid());
create policy "Participants read friend requests" on public.friend_requests for select to authenticated using (sender_id = auth.uid() or receiver_id = auth.uid());
create policy "Users send friend requests" on public.friend_requests for insert to authenticated with check (sender_id = auth.uid());
create policy "Receiver responds to friend requests" on public.friend_requests for update to authenticated using (receiver_id = auth.uid()) with check (receiver_id = auth.uid());
create policy "Events visible to signed-in users" on public.community_events for select to authenticated using (true);
create policy "Users create events" on public.community_events for insert to authenticated with check (created_by = auth.uid() and (room_id is null or exists(select 1 from public.rooms r where r.id = room_id and r.host_id = auth.uid())));
create policy "Event creator or staff update events" on public.community_events for update to authenticated using (created_by = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[])) with check (created_by = auth.uid() or public.has_role(auth.uid(), array['owner','admin','moderator']::public.app_role[]));
create policy "System settings visible to staff" on public.system_settings for select to authenticated using (public.has_role(auth.uid(), array['owner','admin']::public.app_role[]));
create policy "Only owner changes system settings" on public.system_settings for all to authenticated using (public.has_role(auth.uid(), array['owner']::public.app_role[])) with check (public.has_role(auth.uid(), array['owner']::public.app_role[]));

alter publication supabase_realtime add table public.rooms, public.room_members, public.room_seats, public.messages, public.reports, public.community_events;
