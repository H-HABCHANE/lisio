package fr.lisio.contenu;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Pages de contenu, en tranche web : les repositories sont simulés (aucune base de données). */
@WebMvcTest(ContenuController.class)
class ContenuControllerTest {

    private static final Niveau SIXIEME = new Niveau("6e", "Sixième", "college", (short) 6);
    private static final Chapitre FRACTIONS = new Chapitre(SIXIEME, "fractions", "Les fractions", (short) 1);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NiveauRepository niveaux;

    @MockitoBean
    private ChapitreRepository chapitres;

    @MockitoBean
    private LeconRepository lecons;

    @Test
    void laPageDUnNiveauListeSesChapitres() throws Exception {
        given(niveaux.findByCode("6e")).willReturn(Optional.of(SIXIEME));
        given(chapitres.findByNiveauCodeOrderByOrdreAsc("6e")).willReturn(List.of(FRACTIONS));

        mockMvc.perform(get("/niveaux/6e"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Maths en Sixième")))
                .andExpect(content().string(containsString("/niveaux/6e/fractions")));
    }

    @Test
    void unNiveauInconnuRenvoie404() throws Exception {
        given(niveaux.findByCode("7e")).willReturn(Optional.empty());

        mockMvc.perform(get("/niveaux/7e")).andExpect(status().isNotFound());
    }

    @Test
    void laPageDUnChapitreAfficheSesLeconsEtLeursFormules() throws Exception {
        given(niveaux.findByCode("6e")).willReturn(Optional.of(SIXIEME));
        given(chapitres.findByNiveauCodeAndSlug("6e", "fractions")).willReturn(Optional.of(FRACTIONS));
        given(lecons.findByChapitreIdOrderByOrdreAsc(FRACTIONS.getId())).willReturn(List.of(
                new Lecon(FRACTIONS, "partage", "Qu'est-ce qu'une fraction ?",
                        "Une fraction : \\(\\frac{3}{4}\\).\n\nDeuxième paragraphe.", (short) 1)));

        mockMvc.perform(get("/niveaux/6e/fractions"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Les fractions")))
                .andExpect(content().string(containsString("\\frac{3}{4}"))) // la formule LaTeX arrive intacte
                .andExpect(content().string(containsString("Deuxième paragraphe.")))
                .andExpect(content().string(containsString("katex.min.js")));
    }

    @Test
    void unChapitreInconnuRenvoie404() throws Exception {
        given(niveaux.findByCode("6e")).willReturn(Optional.of(SIXIEME));
        given(chapitres.findByNiveauCodeAndSlug("6e", "inconnu")).willReturn(Optional.empty());

        mockMvc.perform(get("/niveaux/6e/inconnu")).andExpect(status().isNotFound());
    }
}
