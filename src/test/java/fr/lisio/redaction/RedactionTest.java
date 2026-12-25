package fr.lisio.redaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RedactionTest {

    @ParameterizedTest
    @CsvSource({ "Théorème de Pythagore, theoreme-de-pythagore", "'  Cœur & nœud ! ', coeur-noeud", "2 + 2, 2-2" })
    void leSlugEstLisibleDansUneUrl(String titre, String attendu) {
        assertThat(Slug.depuis(titre)).isEqualTo(attendu);
    }

    @Test
    void leSlugTientDansSaColonneSansTiretFinal() {
        assertThat(Slug.depuis("a".repeat(200))).hasSize(80);
        assertThat(Slug.depuis("a".repeat(79) + " bcd")).isEqualTo("a".repeat(79));
        assertThatIllegalArgumentException().isThrownBy(() -> Slug.depuis("???"));
        assertThatIllegalArgumentException().isThrownBy(() -> Slug.depuis(null));
    }

    @ParameterizedTest
    @CsvSource({ "\\(x, formule non fermée", "x\\), formule fermée sans être ouverte", "\\[x\\), formule fermée sans être ouverte",
            "\\(\\[x\\]\\), formule ouverte dans une autre formule", "\\(\\frac{1\\), accolade non fermée",
            "\\(1}\\), accolade fermée sans être ouverte" })
    void uneFormuleFausseEstExpliquee(String texte, String probleme) {
        assertThat(Formules.probleme(texte)).contains(probleme);
    }

    @ParameterizedTest
    @CsvSource({ "Sans formule {", "\\(\\frac{1}{2}\\) puis \\[x\\]", "\\(\\{1\\}\\)", "fin \\" })
    void unTexteCorrectPasse(String texte) {
        assertThat(Formules.probleme(texte)).isEmpty();
    }

    @Test
    void leTempsDeLectureCompteMotsEtFormules() {
        assertThat(TempsDeLecture.minutes(null)).isZero();
        assertThat(TempsDeLecture.minutes("  ")).isZero();
        assertThat(TempsDeLecture.minutes("mot ".repeat(150))).isEqualTo(1);
        assertThat(TempsDeLecture.minutes("mot ".repeat(151))).isEqualTo(2);
        assertThat(TempsDeLecture.minutes("\\(a b c\\) ".repeat(6))).isEqualTo(1);
        assertThat(TempsDeLecture.minutes("\\[a\\] ".repeat(7))).isEqualTo(2);
    }

    @Test
    void laPremierePlaceLibreEstReutilisee() {
        assertThat(Ordre.premierLibre(List.of())).isEqualTo((short) 1);
        assertThat(Ordre.premierLibre(List.of((short) 1, (short) 3))).isEqualTo((short) 2);
    }
}
