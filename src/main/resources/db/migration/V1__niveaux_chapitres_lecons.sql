-- LISIO : structure du contenu de maths. Niveau (CP, 6e, 2de...) → chapitres → leçons.
-- Migration appliquée = immuable : toute correction passe par une nouvelle migration (V2, V3...).

CREATE TABLE niveau (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code    VARCHAR(10)  NOT NULL UNIQUE,              -- utilisé dans les URL : cp, 6e, 2de...
    nom     VARCHAR(50)  NOT NULL,                     -- affiché : « CP », « Sixième »...
    cycle   VARCHAR(10)  NOT NULL CHECK (cycle IN ('primaire', 'college', 'lycee')),
    ordre   SMALLINT     NOT NULL UNIQUE               -- pour trier du CP à la Terminale
);

CREATE TABLE chapitre (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    niveau_id   BIGINT       NOT NULL REFERENCES niveau (id),
    slug        VARCHAR(80)  NOT NULL,                 -- utilisé dans les URL : fractions, theoreme-de-pythagore...
    titre       VARCHAR(150) NOT NULL,
    ordre       SMALLINT     NOT NULL,
    UNIQUE (niveau_id, slug),
    UNIQUE (niveau_id, ordre)
);

CREATE TABLE lecon (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    chapitre_id  BIGINT       NOT NULL REFERENCES chapitre (id),
    slug         VARCHAR(80)  NOT NULL,
    titre        VARCHAR(150) NOT NULL,
    contenu      TEXT         NOT NULL,                -- texte de la leçon, formules écrites en LaTeX (affichées par KaTeX)
    ordre        SMALLINT     NOT NULL,
    UNIQUE (chapitre_id, slug),
    UNIQUE (chapitre_id, ordre)
);

-- Index sur les clés étrangères : PostgreSQL ne les crée pas automatiquement
CREATE INDEX idx_chapitre_niveau ON chapitre (niveau_id);
CREATE INDEX idx_lecon_chapitre ON lecon (chapitre_id);
