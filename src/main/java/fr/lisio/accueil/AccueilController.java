package fr.lisio.accueil;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Page d'accueil : le contrôleur prépare les données, Thymeleaf fabrique la page HTML. */
@Controller
public class AccueilController {

    @GetMapping("/")
    public String accueil(Model model) {
        model.addAttribute("titre", "Les maths, du CP à la Terminale");
        // Contenu provisoire : il viendra de la base de données en phase 2
        model.addAttribute("niveaux", List.of("Primaire (CP – CM2)", "Collège (6e – 3e)", "Lycée (2de – Terminale)"));
        return "accueil"; // → src/main/resources/templates/accueil.html
    }
}
