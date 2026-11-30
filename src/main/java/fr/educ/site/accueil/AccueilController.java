package fr.educ.site.accueil;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Page d'accueil : le contrôleur prépare les données, Thymeleaf fabrique la page HTML. */
@Controller
public class AccueilController {

    @GetMapping("/")
    public String accueil(Model model) {
        model.addAttribute("titre", "Apprendre le DevOps et le MLOps");
        // Contenu provisoire : il viendra de la base de données en phase 2
        model.addAttribute("cours", List.of("Docker", "Kubernetes", "CI/CD avec GitHub Actions", "MLOps avec MLflow"));
        return "accueil"; // → src/main/resources/templates/accueil.html
    }
}
