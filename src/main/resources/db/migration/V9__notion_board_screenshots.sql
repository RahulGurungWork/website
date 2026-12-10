-- Screenshots of the Notion project management board ("Priorita"), from the personal brand screenshot folder
-- (2026-12-10), as WebP so the card cover stays light (Lighthouse LCP). The files are in static/img/projects/;
-- they go after any image uploaded in the admin panel.
insert into project_image (project_id, path, alt_en, alt_de, sort_order)
select p.id, i.path, i.alt_en, i.alt_de,
       coalesce((select max(sort_order) from project_image where project_id = p.id), 0) + i.step
from (values
  ('notion-board.webp',
    'The Priorita board in Notion: a table of tasks with description, Eisenhower section (Do or Delegate) and duration in minutes.',
    'Das Priorita-Board in Notion: eine Tabelle mit Aufgaben, Beschreibung, Eisenhower-Bereich (Do oder Delegate) und Dauer in Minuten.',
    10),
  ('notion-new-task.webp',
    'A new task in Notion with fields for description, due date, duration and end, and the priority levels from Very Important to Not Important.',
    'Eine neue Aufgabe in Notion mit Feldern für Beschreibung, Fälligkeit, Dauer und Ende sowie den Prioritätsstufen von Very Important bis Not Important.',
    20)
) as i (path, alt_en, alt_de, step)
join project p on p.slug = 'notion-workspace-prototype'
where not exists (select 1 from project_image x where x.path = i.path);
