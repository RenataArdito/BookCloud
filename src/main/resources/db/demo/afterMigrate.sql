-- Sample shelf for local exploration, loaded by the "demo" profile (the "dev" profile includes it).
-- A Flyway afterMigrate callback rather than a versioned migration: it is not recorded in the
-- schema history, so switching the profile on and off never breaks Flyway validation. It only
-- inserts when the shelf is empty, so restarts never duplicate books.

INSERT INTO books (title, author, publisher, genre, pages, publication_year, isbn, status, rating, notes, finished_on, created_at, updated_at)
SELECT title, author, publisher, genre, pages, publication_year, isbn, status, rating, notes, finished_on, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
('Divergent',                 'Veronica Roth',     'Katherine Tegen Books',          'DYSTOPIAN',        487, 2012, '9780062024039', 'READ',         4, 'Faction politics hold up better than I remembered.', DATE '2026-06-02'),
('Fourth Wing',               'Rebecca Yarros',    'Entangled Publishing',           'FANTASY',          517, 2023, '9781649374042', 'WANT_TO_READ', NULL, NULL,                                                  NULL),
('Divine Rivals',             'Rebecca Ross',      'Wednesday Books',                'FANTASY',          368, 2023, NULL,            'WANT_TO_READ', NULL, NULL,                                                  NULL),
('Powerless',                 'Lauren Roberts',    'Simon & Schuster',               'YOUNG_ADULT',      NULL, 2023, NULL,           'READING',      NULL, NULL,                                                  NULL),
('Pride and Prejudice',       'Jane Austen',       'Penguin Classics',               'CLASSICS',         480, 2003, '9780141439518', 'READ',         5, 'Re-read for the dialogue alone.',                     DATE '2026-02-14'),
('Frankenstein',              'Mary Shelley',      'Penguin Books',                  'HORROR',           273, 2003, '9780141439471', 'READ',         4, NULL,                                                  DATE '2026-10-31'),
('Dom Casmurro',              'Machado de Assis',  'Penguin-Companhia',              'CLASSICS',         256, 2016, NULL,            'READ',         5, 'Capitu: did she or didn''t she?',                     DATE '2026-03-21'),
('The Left Hand of Darkness', 'Ursula K. Le Guin', 'Ace',                            'SCIENCE_FICTION',  304, 1987, '9780441478125', 'READING',      NULL, NULL,                                                  NULL),
('Dune',                      'Frank Herbert',     'Ace',                            'SCIENCE_FICTION',  535, 1987, '9780441172719', 'READ',         4, NULL,                                                  DATE '2025-11-20'),
('Project Hail Mary',         'Andy Weir',         'Ballantine Books',               'SCIENCE_FICTION',  496, 2021, '9780593135204', 'READ',         5, 'Rocky deserves his own book.',                        DATE '2026-08-09'),
('Circe',                     'Madeline Miller',   'Little, Brown and Company',      'FANTASY',          393, 2018, '9780316556347', 'WANT_TO_READ', NULL, NULL,                                                  NULL),
('Klara and the Sun',         'Kazuo Ishiguro',    'Knopf',                          'LITERARY_FICTION', 304, 2021, '9780593318171', 'WANT_TO_READ', NULL, NULL,                                                  NULL)
) AS demo (title, author, publisher, genre, pages, publication_year, isbn, status, rating, notes, finished_on)
WHERE NOT EXISTS (SELECT 1 FROM books);
