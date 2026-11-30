package fr.lisio.accueil;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

/** Test « en tranche » : seulement la couche web (contrôleur + Thymeleaf), sans démarrer de vrai serveur. */
@WebMvcTest(AccueilController.class)
class AccueilControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void laPageDAccueilAfficheLesNiveaux() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("accueil"))
                .andExpect(content().string(containsString("LISIO")))
                .andExpect(content().string(containsString("Les maths, du CP à la Terminale")))
                .andExpect(content().string(containsString("Collège")));
    }
}
