package fr.lisio.accueil;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import fr.lisio.contenu.Niveau;
import fr.lisio.contenu.NiveauRepository;

/** Test « en tranche » : seulement la couche web ; le repository est simulé (aucune base de données). */
@WebMvcTest(AccueilController.class)
class AccueilControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NiveauRepository niveaux;

    @Test
    void laPageDAccueilAfficheLesNiveauxParCycle() throws Exception {
        given(niveaux.findAllByOrderByOrdreAsc()).willReturn(List.of(
                new Niveau("cp", "CP", "primaire", (short) 1),
                new Niveau("6e", "Sixième", "college", (short) 6)));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"))
                .andExpect(content().string(containsString("LISIO")))
                .andExpect(content().string(containsString("Les maths, du CP à la Terminale")))
                .andExpect(content().string(containsString("Collège")))
                .andExpect(content().string(containsString("/niveaux/6e")));
    }
}
