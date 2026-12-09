-- Image uploads in the admin panel (2026-12-09). The bytes live in the database, so the nightly pg_dump backs them
-- up and the server needs no extra volume. A separate table keeps project lists from loading the bytes.
-- Uploaded images get a project_image.path of 'upload-<uuid>.<ext>', served by ProjectImageController.
create table project_image_data (
  image_id      bigint      primary key references project_image (id) on delete cascade,
  content_type  varchar(50) not null,
  data          bytea       not null
);
