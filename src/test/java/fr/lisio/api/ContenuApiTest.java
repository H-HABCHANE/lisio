package fr.lisio.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import fr.lisio.TestcontainersConfiguration;
import fr.lisio.contenu.ChapitreRepository;
import fr.lisio.contenu.Lecon;
import fr.lisio.contenu.LeconRepository;

/** L'API de bout en bout : vraie sécurité, vrai PostgreSQL. Chaque test est annulé à la fin. */
@SpringBootTest(properties = "ENSEIGNANT_MOT_DE_PASSE=" + ContenuApiTest.MOT_DE_PASSE)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class ContenuApiTest {

    static final String MOT_DE_PASSE = "mot-de-passe-de-test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ChapitreRepository chapitres;

    @Autowired
    private LeconRepository lecons;

    private Long fractions() {
        return chapitres.findByNiveauCodeAndSlug("6e", "fractions").orElseThrow().getId();
    }

    private Lecon premiereLecon() {
        return lecons.findByChapitreIdOrderByOrdreAsc(fractions()).getFirst();
    }

    private static MockHttpServletRequestBuilder saisie(MockHttpServletRequestBuilder requete, String titre, String contenu) {
        return requete.with(httpBasic("enseignant", MOT_DE_PASSE)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"titre\": \"%s\", \"contenu\": \"%s\"}".formatted(titre, contenu));
    }

    @Test
    void laLectureEstLibre() throws Exception {
        mvc.perform(get("/api/niveaux")).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.code == '6e')]").exists());
        mvc.perform(get("/api/niveaux/6e/chapitres")).andExpect(jsonPath("$[0].slug").value("fractions"));
        mvc.perform(get("/api/chapitres/{id}/lecons", fractions())).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].minutes").isNumber());
        mvc.perform(get("/")).andExpect(status().isOk()); // le site public n'est pas touché par la sécurité
    }

    @Test
    void ceQuiNExistePasRenvoie404() throws Exception {
        mvc.perform(get("/api/niveaux/7e/chapitres")).andExpect(status().isNotFound());
        mvc.perform(get("/api/chapitres/0/lecons")).andExpect(status().isNotFound());
        mvc.perform(saisie(put("/api/lecons/0"), "Titre", "Texte")).andExpect(status().isNotFound());
    }

    @Test
    void sansCompteAucuneEcritureNEstPossible() throws Exception {
        Long id = premiereLecon().getId();
        mvc.perform(post("/api/chapitres/{id}/lecons", fractions())).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/lecons/{id}", id)).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/lecons/{id}", id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/moi")).andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
        mvc.perform(delete("/api/lecons/{id}", id).with(httpBasic("enseignant", "faux")))
                .andExpect(status().isUnauthorized());
        assertThat(lecons.existsById(id)).isTrue();
    }

    @Test
    void uneLeconCreeePrendLaPremierePlaceLibre() throws Exception {
        mvc.perform(saisie(post("/api/chapitres/{id}/lecons", fractions()), "Écrire une fraction", "Soit \\\\(\\\\frac{1}{2}\\\\)."))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.slug").value("ecrire-une-fraction"))
                .andExpect(jsonPath("$.contenu").value("Soit \\(\\frac{1}{2}\\)."))
                .andExpect(jsonPath("$.ordre").value(3));
    }

    @Test
    void deuxLeconsDuMemeTitreSontRefusees() throws Exception {
        mvc.perform(saisie(post("/api/chapitres/{id}/lecons", fractions()), "Nouvelle", "a")).andExpect(status().isCreated());
        mvc.perform(saisie(post("/api/chapitres/{id}/lecons", fractions()), "nouvelle !", "b")).andExpect(status().isConflict());
    }

    @Test
    void uneFormuleMalFermeeEstRefuseeAvecLaRaison() throws Exception {
        mvc.perform(saisie(post("/api/chapitres/{id}/lecons", fractions()), "Titre", "Soit \\\\(x"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("formule non fermée"));
        mvc.perform(saisie(put("/api/lecons/{id}", premiereLecon().getId()), "Titre", "Soit \\\\(x"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void unTitreVideOuSansLettreEstRefuse() throws Exception {
        mvc.perform(saisie(post("/api/chapitres/{id}/lecons", fractions()), " ", "a")).andExpect(status().isBadRequest());
        mvc.perform(saisie(post("/api/chapitres/{id}/lecons", fractions()), "???", "a"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void modifierGardeLeLienDeLaLecon() throws Exception {
        Lecon lecon = premiereLecon();
        String slug = lecon.getSlug();
        mvc.perform(saisie(put("/api/lecons/{id}", lecon.getId()), "Autre titre", "Autre texte"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Autre titre"))
                .andExpect(jsonPath("$.slug").value(slug));
    }

    @Test
    void supprimerRetireLaLecon() throws Exception {
        Long id = premiereLecon().getId();
        mvc.perform(delete("/api/lecons/{id}", id).with(httpBasic("enseignant", MOT_DE_PASSE)))
                .andExpect(status().isNoContent());
        assertThat(lecons.existsById(id)).isFalse();
    }

    @Test
    void laDocumentationOpenApiDecritLesLecons() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/lecons/{id}'].put").exists());
    }
}
