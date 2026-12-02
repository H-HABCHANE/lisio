package fr.lisio.contenu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import fr.lisio.TestcontainersConfiguration;

/**
 * Test de la couche données sur un VRAI PostgreSQL (Testcontainers) : migrations Flyway V1 + V2 appliquées,
 * vraies requêtes SQL générées par Spring Data. Chaque test est annulé à la fin (transaction) : rien ne reste.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // garder PostgreSQL, pas une base en mémoire
@Import(TestcontainersConfiguration.class)
class ChapitreRepositoryTest {

    @Autowired
    private NiveauRepository niveaux;

    @Autowired
    private ChapitreRepository chapitres;

    @Autowired
    private LeconRepository lecons;

    @Test
    void lesDouzeNiveauxSontTriesDuCpALaTerminale() {
        assertThat(niveaux.findAllByOrderByOrdreAsc())
                .hasSize(12)
                .extracting(Niveau::getCode)
                .startsWith("cp", "ce1")
                .endsWith("1re", "tle");
    }

    @Test
    void laSixiemeContientLeChapitreDesFractions() {
        assertThat(chapitres.findByNiveauCodeOrderByOrdreAsc("6e"))
                .extracting(Chapitre::getSlug)
                .containsExactly("fractions");
    }

    @Test
    void unChapitreSeRetrouveParNiveauEtSlugAvecSesLecons() {
        Chapitre fractions = chapitres.findByNiveauCodeAndSlug("6e", "fractions").orElseThrow();

        assertThat(lecons.findByChapitreIdOrderByOrdreAsc(fractions.getId()))
                .extracting(Lecon::getSlug)
                .containsExactly("quest-ce-quune-fraction", "fractions-egales");
        assertThat(chapitres.findByNiveauCodeAndSlug("4e", "fractions")).isEmpty(); // le même slug, mais pas en 4e
    }
}
