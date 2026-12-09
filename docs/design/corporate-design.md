# Corporate design v2 – P008-Portfolio

Status: **implemented on branch `feat/rebrand-v2`** (2026-12-04). Replaces the v1 draft of 2026-11-06
(crimson/amber, Bricolage Grotesque), which never went live.

- **Source of truth for design:** Figma "rg_ · Corporate Design & Website", pages *Corporate Design — v2*,
  *Components — v2*, *Website — v2* and *Admin — v2*.
- **Source of truth for values in code:** `src/main/scss/abstracts/_tokens.scss`. Keep names and values in
  step with the Figma variables. When the two disagree, fix one of them.
- Assets: [`docs/design/assets/`](assets/) (outlined SVG, no font needed, no external references).

---

## 1. Identity

Rahul Gurung, Informatiker EFZ Applikationsentwicklung in training (gibb Bern, 2025–2029). Goal after the
apprenticeship: junior Java backend developer.

**Positioning:** an apprentice who builds real, working software, listens first and is honest about where he
stands. The site itself is the proof: tested (browser + axe), accessible (WCAG 2.1 AA), private (no cookies,
no third parties), deployed by CI.

**Brand line:** *Curious. Reliable. Ready to learn.* / *Neugierig. Verlässlich. Lernbereit.*

**Values** (home page, "What defines me"): **Listening** – first understand what people need, then build.
**Care** – clean structure, reliable results, honest communication. **Learning** – keep going until it is
clear why something works.

**Personality:** calm, warm, precise. Forest green and chalk paper, one typeface family, a blinking cursor as
the only playful element. Never neon, gradients, glassmorphism or stock photos.

## 2. Tone of voice

Unchanged from v1: first person, active voice, short sentences (B1 level), concrete over abstract, no hype
words. EN neutral "you", DE **Sie**-form, Swiss Standard German without ß. Errors say what happened and what
to do next. Buttons are verbs. Skill levels are words (*Learning / Comfortable / Strong*), never percentages.

## 3. Logo

**Wordmark "rg_"** in Atkinson Hyperlegible Mono Bold. The underscore is the cursor: always ready to learn.
It is the only part in the accent colour.

| File | Use |
|---|---|
| `assets/wordmark.svg` | Ink "rg" + Forest "_", on Chalk/White |
| `assets/wordmark-on-dark.svg` | Chalk "rg" + Mint "_", on Ink/Forest |
| `assets/favicon.svg` | Tile: Forest, radius 12/64, Chalk "rg", Mint "_". Favicon, app icon, avatars (min. 16 px) |
| `assets/monogram-light.svg` | Tile on Mint, Ink "rg", Forest "_" |

On the website the logo stays **live text** (`.logo` with `.cursor`), sharp and accessible.
`static/favicon.svg`, `favicon.ico` and `apple-touch-icon.png` are generated from the tile.

**Don't:** recolour the letters, colour the underscore anything but Forest (light) / Mint (dark), add
effects, set it in another font, use capitals.

**Cursor:** headings may end in a Forest "_" (hero, contact band, page titles). It blinks once per page view
(1 s) and never with reduced motion. It is decorative (`aria-hidden`).

## 4. Colour

### Primitives

| Name | Hex | | Name | Hex |
|---|---|---|---|---|
| Ink 900 | `#151E2A` | | Mint 300 | `#CFE8DC` |
| Ink 700 | `#3A4354` | | Mint 100 | `#E7F3ED` |
| Ink 500 | `#5E6674` | | Chalk 50 | `#F6F7F4` |
| Forest 950 | `#0A2B25` | | White | `#FFFFFF` |
| Forest 900 | `#0F3B33` | | Line 200 | `#DCE3DF` |
| Forest 700 | `#1D5A4C` | | Wine 700 | `#8E2A3B` |

### Semantic tokens (CSS custom properties `--color-…`)

| Token | Value | Used for |
|---|---|---|
| `bg-page` | Chalk 50 | Page, header |
| `bg-surface` | White | Cards, panels, inputs, Values band |
| `bg-subtle` | Mint 100 | Card visuals, tags, About band, hover of secondary/ghost buttons |
| `bg-accent` | Mint 300 | "My path" panel, active admin nav item |
| `bg-brand` | Forest 900 | Code card, contact band |
| `bg-inverse` | Ink 900 | Footer, admin sidebar |
| `action-primary` / `-hover` | Forest 900 / 950 | Primary button |
| `text-primary` / `-secondary` | Ink 900 / Ink 500 | Text |
| `text-brand` | Forest 900 | Links, labels, ghost and secondary buttons |
| `text-on-brand` | Chalk 50 | Text on Forest/Ink |
| `text-accent-on-dark` | Mint 300 | Secondary text, cursor and focus ring on dark |
| `border-default` / `-brand` / `-strong` | Line 200 / Forest 900 / Ink 900 | Hairlines / secondary button / inputs |
| `feedback-danger` | Wine 700 | Errors, danger button |

Contrast (WCAG 2.1, computed): Ink 900 on Chalk 15.6:1, on White 16.8:1 · Ink 500 on Chalk 5.4:1, on White
5.8:1, on Mint 100 5.1:1 · Forest 900 on Chalk 11.5:1, on Mint 100 10.9:1, on Mint 300 9.6:1 · Chalk on Forest
11.5:1 · Mint 300 on Forest 9.6:1, on Ink 13.0:1 · Wine on White 8.3:1, Chalk on Wine 7.7:1.
**Ink 500 on Mint 300 is 4.47:1 and fails AA:** on Mint 300 surfaces use Ink 900 for text. Line 200 is
decorative only; inputs use the Ink 900 border (≥ 3:1).

**Light only.** v2 has no dark theme; `color-scheme: light`. A dark theme would need its own Figma variables
first.

## 5. Typography

One family, self-hosted (`static/fonts/`, WOFF2 Latin subset, `font-display: swap`, OFL 1.1, licence in
`static/fonts/OFL.txt`): **Atkinson Hyperlegible Next** 400/600/700 for everything, **Atkinson Hyperlegible
Mono** 400/700 for the logo, code and numbers.

| Style | Desktop | Mobile (< 768 px) | Weight |
|---|---|---|---|
| Hero | 72/80, −1.5 % | 40/48 | 700 |
| Display | 64/72, −1.5 % | 40/48 | 700 |
| Band (contact) | 56/64, −1.5 % | 32/40 | 700 |
| H1 | 48/56 | 32/40 | 700 |
| H2 | 36/44, −0.5 % | 28/36 | 700 |
| H3 | 24/32 | 22/30 | 600 |
| H4 | 20/28 | 18/26 | 600 |
| Body large | 20/32 | | 400 |
| Body | 17/28 | | 400 |
| Small | 14/22 | | 400 |
| Label | 13/16, uppercase, +6 % | | 600 |
| Button | 16/20 | | 600 |
| Code | 15/24 mono | | 400 |

Running text max. 640 px (~68 characters).

## 6. Spacing, radius, layout

Spacing (8 px system): `xs` 4 · `sm` 8 · `md` 16 · `lg` 24 · `xl` 32 · `2xl` 48 · `3xl` 64 · `4xl` 96.
Radius: `sm` 6 (inner screenshot) · `md` 12 (inputs, screenshot frame, tile) · `lg` 20 (cards, panels) ·
`full` (buttons, tags). Container max. 1280 px, margins 80 px desktop / 20 px mobile. No shadows.

## 7. Components (Figma: Components — v2)

| Component | Class | Notes |
|---|---|---|
| Button | `.btn` + `.btn-primary` / `-secondary` / `-ghost` / `-inverse` / `-danger` / `-link` | Pill, label underlined (except the two hero buttons on the home page), optional `→` (`.btn-arrow`, moves 4 px on hover). One primary per view. Inverse on Forest/Ink. Danger only on confirm pages |
| Tag | `.chips li` | Mint 100 pill, Forest 14/22 600. White on Mint bands (`.chips-on-subtle`) |
| Badge | `.badge` / `.badge-outline` | Admin status: filled = on, outline = off, always with a word |
| Navigation | `.site-header` | Sticky, Chalk, hairline. Links, `DE / EN` switch (44 px targets), CV button. On phones the links take a second row |
| Project card | `.card` | White, 20 px radius, 2:1 Mint visual, tags, H3, summary, "→" link. Only the link is a link |
| Code card | `.code-card` | Forest, window dots, mono. Decorative (`aria-hidden`) |
| Input | `.field` | Label 600 above, 1 px Ink border, radius 12, hint 14 px below. Error: 2 px Wine border, Wine message |
| Status | `.form-status` (`.form-errors`) | Mint panel with Forest edge; errors with Wine edge on white |
| Certificate row | `.cert` | Name, issuer, date (mono), credential link; stacks on phones |
| Footer | `.site-footer` | Ink, wordmark on dark, brand line in Mint, links in Chalk |
| Contact band | `fragments/contact-band.html` | Forest band at the end of home, projects and certificates |
| Admin sidebar | `.admin-sidebar` | Ink, 256 px, active item Mint 300 pill; top bar on phones |
| Screenshot frame | `.gallery figure` | White frame, radius 12 outside, 6 inside |

Focus: 2 px page colour + 2 px Forest ring (`focus-ring` mixin); on dark: 2 px Forest + 2 px Mint. Never
removed. Minimum target 44 × 44 px.

**Motion** (`base/_motion.scss`): calm and short, only with `prefers-reduced-motion: no-preference`.
Colour and underline changes fade (150 ms); cards lift 4 px and take the Forest edge on hover/focus; the
first block of a page rises in once (500 ms); cards, values, certificates and the contact band rise in while
scrolling (CSS scroll-driven animations, no JavaScript; browsers without them just show the content).
Browser tests run with reduced motion, so axe checks the final state.

**CV PDF** (`templates/cv/cv.html`, OpenHTMLToPDF): same palette and type on A4, one page. Name 28 pt,
role in Forest, `rg_` wordmark top right, labels in Forest caps, technologies as Mint 100 tags, dates in
Mono. OpenHTMLToPDF reads TrueType only, so static TTF copies of the fonts live in `cv/fonts/` (classpath,
not served) and are embedded as subsets.

## 8. Imagery

Project illustrations (`fragments/project-art.html`): flat inline SVG coloured by the `--art-*` tokens (Mint
background, white windows, Ink outlines, **one Forest element** per illustration, Mint 300 as highlight). No
people, no 3D, no stock photos. Screenshots: real, current, in the screenshot frame, with alt text.

## 9. Implementation

SCSS in `src/main/scss`, compiled by `dart-sass-maven-plugin` (Dart Sass pinned in `pom.xml`) to
`static/css/app.css` in `generate-resources`. No Bootstrap, no CDN. Structure: `abstracts/` (tokens, mixins) →
`base/` (fonts, root variables, reset, typography) → `layout/` → `components/` → `pages/`.

## 10. Open points

- **Content in Figma vs. the site.** The Figma home page uses some facts that differ from the live texts
  (location Bern vs. Flamatt, a 2022–2024 apprenticeship, "German fluent", an internship from July 2027).
  The site keeps its current facts; only brand copy (headline, values, contact heading, brand line) comes
  from Figma. Decide which is right and align Figma or the messages.
- Project detail extras from Figma (role/context/tools facts row, workflow diagram, "at a glance" box,
  "next project" band) need new data fields per project.
- Admin dashboard stats cards and the delete dialog as an overlay (now a separate confirm page).
- No project has real screenshots yet; all cards and detail pages show the illustration. Adding them
  needs files in `static/img/projects/` plus `project_image` rows (Flyway); the admin panel has no upload yet.
