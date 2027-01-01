-- Harden seat reservation and bootstrap room host membership.
drop policy if exists "Room members reserve own seat" on public.room_seats;
drop policy if exists "Room host initializes seats" on public.room_seats;

create or replace function public.bootstrap_room()
returns trigger language plpgsql security definer set search_path = public
as $$
begin
  insert into public.room_members(room_id, user_id, role)
  values(new.id, new.host_id, 'host')
  on conflict (room_id, user_id) do nothing;

  insert into public.room_seats(room_id, seat_number)
  select new.id, n from generate_series(1, new.seat_count) as n
  on conflict do nothing;
  return new;
end;
$$;

create trigger on_room_created after insert on public.rooms
for each row execute procedure public.bootstrap_room();

create or replace function public.reserve_room_seat(_room_id uuid, _seat_number integer)
returns void language plpgsql security definer set search_path = public
as $$
declare
  _room public.rooms%rowtype;
  _existing uuid;
begin
  if auth.uid() is null then raise exception 'Authentication required'; end if;
  select * into _room from public.rooms where id = _room_id and status = 'open' for update;
  if not found then raise exception 'Room unavailable'; end if;
  if not exists(select 1 from public.room_members where room_id = _room_id and user_id = auth.uid()) then
    raise exception 'Join the room first';
  end if;
  if _seat_number < 1 or _seat_number > _room.seat_count then raise exception 'Invalid seat'; end if;
  select user_id into _existing from public.room_seats
    where room_id = _room_id and seat_number = _seat_number for update;
  if _existing is not null and _existing <> auth.uid() then raise exception 'Seat is occupied'; end if;
  update public.room_seats set user_id = auth.uid(), reserved_at = now()
    where room_id = _room_id and seat_number = _seat_number;
  update public.room_members set role = 'speaker'
    where room_id = _room_id and user_id = auth.uid() and role = 'listener';
end;
$$;

create or replace function public.release_room_seat(_room_id uuid)
returns void language plpgsql security definer set search_path = public
as $$
begin
  if auth.uid() is null then raise exception 'Authentication required'; end if;
  update public.room_seats set user_id = null, reserved_at = null
    where room_id = _room_id and user_id = auth.uid();
  update public.room_members set role = 'listener'
    where room_id = _room_id and user_id = auth.uid() and role = 'speaker';
end;
$$;

revoke all on function public.reserve_room_seat(uuid, integer) from public;
revoke all on function public.release_room_seat(uuid) from public;
grant execute on function public.reserve_room_seat(uuid, integer) to authenticated;
grant execute on function public.release_room_seat(uuid) to authenticated;

-- Prevent clients from writing seat ownership directly; all changes go through the locked RPC.
