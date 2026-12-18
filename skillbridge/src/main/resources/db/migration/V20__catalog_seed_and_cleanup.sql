- =====================================================================-- V20 : catalogue (Sprint 2)-- =====================================================================-- 1. Unicité insensible à la casse (R-CAT-01, R-CAT-02), en plus du UNIQUE de V1
CREATE UNIQUE INDEX uq_categories_name_lower ON categories (lower(name));
CREATE UNIQUE INDEX uq_skills_name_lower
    ON skills (lower(name));-- 2. Données initiales : ce sont des données de RÉFÉRENCE (le catalogue),--
pas des données de démonstration. Les comptes de démo viennent au Sprint 9.
INSERT INTO categories (name) VALUES
('Backend'),
('Frontend'),
('Bases de données'),
('DevOps'),
('Data et IA'),
('Mobile'),
('Outils et méthodes');
INSERT INTO skills (name, category_id)
SELECT v.skill_name, c.id
FROM (VALUES
          ('Java',
           'Backend'),
          ('Spring Boot',
           ('Node.js',
            ('Python',
             ('Angular',
              ('TypeScript',
               ('React',
                ('SQL',
                 ('PostgreSQL',
                  ('MongoDB',
                   ('Docker',
                    ('GitHub Actions',
                     ('Linux',
                      'Backend'),
                     'Backend'),
                    'Backend'),
                   'Frontend'),
                  'Frontend'),
                 'Frontend'),
                'Bases de données'),
               'Bases de données'),
              'Bases de données'),
             'DevOps'),
            'DevOps'),
           'DevOps'),
          ('Machine Learning',   'Data et IA'),
          ('Pandas',
           'Data et IA'),
          ('Flutter',
           ('Android',
            ('Git',
             'Mobile'),
            'Mobile'),
           'Outils et méthodes'),
          ('Tests automatisés',  'Outils et méthodes'),
          ('Scrum',
           'Outils et méthodes')
     ) AS v(skill_name, category_name)
         JOIN categories c ON c.name = v.category_name;-- 3. Le champ texte provisoire est remplacé par la table mentor_skills (créée en V1)
ALTER TABLE users DROP COLUMN skills;