package fr.lisio.contenu;

import static org.springframework.http.HttpStatus.NOT_FOUND;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

/** Pages de contenu : /niveaux/6e (les chapitres d'un niveau), /niveaux/6e/fractions (les leçons d'un chapitre). */
@Controller
@RequestMapping("/niveaux")
class ContenuController {

    private final NiveauRepository niveaux;
    private final ChapitreRepository chapitres;
    private final LeconRepository lecons;

    ContenuController(NiveauRepository niveaux, ChapitreRepository chapitres, LeconRepository lecons) {
        this.niveaux = niveaux;
        this.chapitres = chapitres;
        this.lecons = lecons;
    }

    @GetMapping("/{code}")
    String niveau(@PathVariable String code, Model model) {
        model.addAttribute("niveau", trouverNiveau(code));
        model.addAttribute("chapitres", chapitres.findByNiveauCodeOrderByOrdreAsc(code));
        return "niveau";
    }

    @GetMapping("/{code}/{slug}")
    String chapitre(@PathVariable String code, @PathVariable String slug, Model model) {
        Niveau niveau = trouverNiveau(code);
        Chapitre chapitre = chapitres.findByNiveauCodeAndSlug(code, slug)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        // Le niveau vient de sa propre requête : on ne touche pas à chapitre.getNiveau() (chargement LAZY,
        // et open-in-view désactivé : la page n'a plus accès à la base pendant son rendu)
        model.addAttribute("niveau", niveau);
        model.addAttribute("chapitre", chapitre);
        model.addAttribute("lecons", lecons.findByChapitreIdOrderByOrdreAsc(chapitre.getId()));
        return "chapitre";
    }

    private Niveau trouverNiveau(String code) {
        return niveaux.findByCode(code).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }
}
