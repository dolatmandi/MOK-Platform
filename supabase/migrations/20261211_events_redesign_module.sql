-- Additive migration for MOK Events Section Redesign
-- Note: Dynamic module configurations and collections (banners, Jalali calendar entries,
-- debate viewpoint/participants, Oun Ba Man needs/viewpoints, and detailed event applications)
-- are persisted in btmo_system_state keys, while summary submissions mirror into user_requests
-- using existing CHECK-safe request_type values.

insert into btmo_system_state (key, value)
values
  ('mok_events_banners', '{"items":[]}'::jsonb),
  ('mok_event_calendar_entries', '{"items":[]}'::jsonb),
  ('mok_debate_topic_config', '{}'::jsonb),
  ('mok_debate_participants', '{"items":[]}'::jsonb),
  ('mok_oun_ba_man_viewpoints', '{"items":[]}'::jsonb),
  ('mok_oun_ba_man_needs', '{"items":[]}'::jsonb),
  ('mok_event_registrations', '{"items":[]}'::jsonb)
on conflict (key) do nothing;
