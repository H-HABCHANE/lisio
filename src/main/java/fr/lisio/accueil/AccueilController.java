package fr.lisio.accueil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import fr.lisio.contenu.Niveau;
import fr.lisio.contenu.NiveauRepository;

/** Page d'accueil : les niveaux, lus en base et regroupés par cycle (primaire, collège, lycée). */
@Controller
public class AccueilController {

    private final NiveauRepository niveaux;

    AccueilController(NiveauRepository niveaux) { // injection par le constructeur : Spring fournit le repository
        this.niveaux = niveaux;
    }

    @GetMapping("/")
    public String accueil(Model model) {
        Map<String, List<Niveau>> parCycle = niveaux.findAllByOrderByOrdreAsc().stream()
                .collect(Collectors.groupingBy(Niveau::getCycle, LinkedHashMap::new, Collectors.toList()));
        model.addAttribute("titre", "Les maths, du CP à la Terminale");
        model.addAttribute("cycles", parCycle);
        return "accueil";
    }
}
