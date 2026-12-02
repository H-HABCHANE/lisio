-- LISIO : contenu de départ. Les 12 niveaux du CP à la Terminale, puis quelques chapitres et leçons d'exemple.
-- Formules en LaTeX : \( ... \) dans le texte, \[ ... \] centrées sur leur ligne (affichées par KaTeX).
-- Paragraphes séparés par une ligne vide. Apostrophe doublée ('') dans les chaînes SQL.

INSERT INTO niveau (code, nom, cycle, ordre) VALUES
    ('cp',  'CP',         'primaire', 1),
    ('ce1', 'CE1',        'primaire', 2),
    ('ce2', 'CE2',        'primaire', 3),
    ('cm1', 'CM1',        'primaire', 4),
    ('cm2', 'CM2',        'primaire', 5),
    ('6e',  'Sixième',    'college',  6),
    ('5e',  'Cinquième',  'college',  7),
    ('4e',  'Quatrième',  'college',  8),
    ('3e',  'Troisième',  'college',  9),
    ('2de', 'Seconde',    'lycee',   10),
    ('1re', 'Première',   'lycee',   11),
    ('tle', 'Terminale',  'lycee',   12);

INSERT INTO chapitre (niveau_id, slug, titre, ordre) VALUES
    ((SELECT id FROM niveau WHERE code = '6e'),  'fractions',              'Les fractions',             1),
    ((SELECT id FROM niveau WHERE code = '4e'),  'theoreme-de-pythagore',  'Le théorème de Pythagore',  1),
    ((SELECT id FROM niveau WHERE code = '1re'), 'second-degre',           'Le second degré',           1);

INSERT INTO lecon (chapitre_id, slug, titre, contenu, ordre) VALUES
(
    (SELECT c.id FROM chapitre c JOIN niveau n ON c.niveau_id = n.id WHERE n.code = '6e' AND c.slug = 'fractions'),
    'quest-ce-quune-fraction',
    'Qu''est-ce qu''une fraction ?',
    'Une fraction représente un partage. Dans la fraction \(\frac{3}{4}\), le nombre du bas, 4, est le dénominateur : on partage l''unité en 4 parts égales. Le nombre du haut, 3, est le numérateur : on prend 3 de ces parts.

Exemple : une pizza coupée en 8 parts égales, dont on mange 3, représente \(\frac{3}{8}\) de la pizza.',
    1
),
(
    (SELECT c.id FROM chapitre c JOIN niveau n ON c.niveau_id = n.id WHERE n.code = '6e' AND c.slug = 'fractions'),
    'fractions-egales',
    'Des fractions égales',
    'Multiplier le numérateur et le dénominateur par un même nombre non nul ne change pas la fraction :

\[\frac{a}{b} = \frac{a \times k}{b \times k} \quad (k \neq 0)\]

Exemple : \(\frac{1}{2} = \frac{2}{4} = \frac{4}{8}\).',
    2
),
(
    (SELECT c.id FROM chapitre c JOIN niveau n ON c.niveau_id = n.id WHERE n.code = '4e' AND c.slug = 'theoreme-de-pythagore'),
    'enonce',
    'L''énoncé du théorème',
    'Dans un triangle ABC rectangle en A, le carré de l''hypoténuse (le côté opposé à l''angle droit) est égal à la somme des carrés des deux autres côtés :

\[BC^2 = AB^2 + AC^2\]

Exemple : si \(AB = 3\) et \(AC = 4\), alors \(BC^2 = 9 + 16 = 25\), donc \(BC = 5\).',
    1
),
(
    (SELECT c.id FROM chapitre c JOIN niveau n ON c.niveau_id = n.id WHERE n.code = '1re' AND c.slug = 'second-degre'),
    'discriminant',
    'Le discriminant',
    'Pour résoudre l''équation \(ax^2 + bx + c = 0\) avec \(a \neq 0\), on calcule le discriminant :

\[\Delta = b^2 - 4ac\]

Si \(\Delta > 0\), l''équation a deux solutions : \(x = \frac{-b \pm \sqrt{\Delta}}{2a}\). Si \(\Delta = 0\), elle en a une seule : \(x = -\frac{b}{2a}\). Si \(\Delta < 0\), elle n''a aucune solution réelle.',
    1
);
