# Admin panel (Release 2)

HERMES phase: Implementation done. Status: live since 2026-10-30 (planned 2026-10-29). Login decision: [ADR 0005](../adr/0005-admin-login.md).

The admin panel lets Rahul manage the site content in the browser instead of writing Flyway scripts and redeploying.

## Scope

| ID | Requirement | In this release |
| :--- | :--- | :--- |
| FR5 | Admin login; create, edit, publish/hide, delete and reorder projects | Yes |
| FR9 | Create, edit and delete certifications | Yes |
| FR14 | Read contact messages, see whether the email was sent, mark as read, delete | Yes (new) |
| – | Image uploads for project screenshots | Added 2026-12-09 (step A6) |
| – | Change the texts of the public site (EN + DE) without a release | Added 2026-12-10 (step A7) |

Admin pages exist in English and German (`/en/admin/…`, `/de/admin/…`) with the same language switcher as the public
site.

## What the admin can edit

- **Project:** slug, status (current/past), start and end date, repository and demo link, order, published,
  technologies (pick existing or add new), title, summary and description in EN and DE (both required to publish).
- **Certification:** name, issuer, date, category, credential link, order.
- **Message:** read only; mark as read, delete. Needs a new column `read_at` (migration V7).
- **Project images** (edit page, section "Images"): upload PNG, JPEG, WebP or GIF up to 5 MB with alt texts in EN and
  DE, move up/down, delete. The first image is the cover on the card and the detail page. The bytes are stored in
  PostgreSQL (table `project_image_data`, migration V8), so the nightly `pg_dump` backs them up and the server needs no
  extra volume; they are served at `/img/projects/upload-<uuid>.<ext>` with a one-year cache. The file type is checked
  by its first bytes, not its name, so SVG or HTML can never be uploaded.
- **Texts** (page "Texts"): every text of the public site from `i18n/messages*.properties`, grouped by the first part
  of its key (home page, about me, contact, CV, ...), in English and German. A change is stored in the table
  `site_text` (migration V10) and wins over the file at once, without a deploy; an empty field or the default text
  removes the change. The files stay the defaults (and the source for new texts). The admin panel's own texts are not
  editable, so a bad edit cannot lock the admin out. Texts with placeholders such as `{0}` are checked before saving.
  The legal notice and privacy pages are templates and still change only with a release.
- **Dates** in admin forms are typed as `dd.mm.yyyy` (e.g. 26.07.2024), the same as in the admin lists, instead of the
  browser's date picker whose format depends on the browser language.

## Steps (one 3-hour session each)

| Step | Content | Done when |
| :--- | :--- | :--- |
| A1 | Spring Security, login page EN/DE with password + TOTP code, lockout, logout, `AdminSetup` helper, empty dashboard | Login works locally with an authenticator app; all public tests still pass. Built 2026-10-29 on branch `feature/a1-admin-login` |
| A2 | Projects: list, create, edit, delete, publish/hide, order, technologies, EN + DE texts | A new project appears on the public site without a deploy. Built 2026-10-30; delete asks on its own page first |
| A3 | Certifications: list, create, edit, delete | Changes show on the certificates page and in the CV. Built 2026-10-30, plus ordering within each group |
| A4 | Messages: inbox, detail, mark read, delete (V7 `read_at`) | Inbox shows new messages first. Built 2026-10-30: opening marks as read, "mark as unread", reply via email link, times in Swiss time |
| A5 | Browser tests for login and editing, axe on admin pages, docs, deploy with the new `.env` values | Live admin works over HTTPS; CI green. Done 2026-10-30: `AdminBrowserIT` (axe found and fixed black table text in dark mode), deployed with V7, login configured in the server `.env` and tested live |
| A6 | Project images: upload, order, delete; dates as dd.mm.yyyy | Built 2026-12-09: `ProjectImageAdminControllerTest`, `ProjectImageAdminServiceIT` |
| A7 | Site texts: edit the public texts in EN and DE (V10 `site_text`) | Built 2026-12-10: `SiteTextMessageSourceTest`, `SiteTextAdminServiceTest`, `SiteTextAdminControllerTest`, `SiteTextRepositoryIT` |

## Tests

- Unit: TOTP against the RFC 6238 vectors, code reuse rejected, lockout counter, form validation.
- Feature (MockMvc): every admin URL redirects to the login when logged out; forms without CSRF token are rejected;
  the contact form still works with CSRF.
- Integration: create, edit, publish and delete against PostgreSQL; the public pages reflect the changes.
- Browser + axe: log in with a generated code, create a project, see it on the public page; no WCAG violations on
  admin pages.

## Risks

| Risk | Mitigation |
| :--- | :--- |
| Spring Security changes public behaviour (CSRF, caching) | Full test suite and Lighthouse before deploy |
| Lost authenticator app | Recovery with `AdminSetup` and SSH access to the server |
| Editing mistakes on the live site | Delete asks for confirmation; nightly backup (M8 follow-up) before go-live of the admin |
