-- Site texts edited in the admin panel (2026-12-10). The texts in i18n/messages*.properties stay the defaults; a row
-- here replaces one of them in one language. Deleting the row brings the default back.
create table site_text (
  message_key  varchar(200)  not null,
  locale       varchar(2)    not null check (locale in ('en', 'de')),
  text         varchar(4000) not null,
  updated_at   timestamptz   not null default now(),
  primary key (message_key, locale)
);
