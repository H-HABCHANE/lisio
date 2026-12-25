package fr.lisio.api;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.lisio.contenu.Chapitre;
import fr.lisio.contenu.Lecon;
import fr.lisio.contenu.Niveau;
import fr.lisio.redaction.TempsDeLecture;

/** API REST du contenu. Lecture libre ; écriture réservée au rôle ENSEIGNANT (voir SecuriteConfig). */
@RestController
@RequestMapping("/api")
class ContenuApi {

    // Les entités JPA ne sortent jamais de l'API : ces objets fixent ce que voit le client.
    record NiveauVue(String code, String nom, String cycle) {
        static NiveauVue de(Niveau n) {
            return new NiveauVue(n.getCode(), n.getNom(), n.getCycle());
        }
    }

    record ChapitreVue(Long id, String slug, String titre) {
        static ChapitreVue de(Chapitre c) {
            return new ChapitreVue(c.getId(), c.getSlug(), c.getTitre());
        }
    }

    record LeconVue(Long id, String slug, String titre, String contenu, short ordre, int minutes) {
        static LeconVue de(Lecon l) {
            return new LeconVue(l.getId(), l.getSlug(), l.getTitre(), l.getContenu(), l.getOrdre(),
                    TempsDeLecture.minutes(l.getContenu()));
        }
    }

    record LeconSaisie(@NotBlank @Size(max = 150) String titre, @NotBlank @Size(max = 20_000) String contenu) {
    }

    private final RedactionService redaction;

    ContenuApi(RedactionService redaction) {
        this.redaction = redaction;
    }

    @GetMapping("/niveaux")
    List<NiveauVue> niveaux() {
        return redaction.niveaux().stream().map(NiveauVue::de).toList();
    }

    @GetMapping("/niveaux/{code}/chapitres")
    List<ChapitreVue> chapitres(@PathVariable String code) {
        return redaction.chapitres(code).stream().map(ChapitreVue::de).toList();
    }

    @GetMapping("/chapitres/{id}/lecons")
    List<LeconVue> lecons(@PathVariable Long id) {
        return redaction.lecons(id).stream().map(LeconVue::de).toList();
    }

    @PostMapping("/chapitres/{id}/lecons")
    ResponseEntity<LeconVue> creer(@PathVariable Long id, @Valid @RequestBody LeconSaisie saisie) {
        Lecon lecon = redaction.creer(id, saisie.titre(), saisie.contenu());
        return ResponseEntity.created(URI.create("/api/lecons/" + lecon.getId())).body(LeconVue.de(lecon));
    }

    @PutMapping("/lecons/{id}")
    LeconVue modifier(@PathVariable Long id, @Valid @RequestBody LeconSaisie saisie) {
        return LeconVue.de(redaction.modifier(id, saisie.titre(), saisie.contenu()));
    }

    @DeleteMapping("/lecons/{id}")
    ResponseEntity<Void> supprimer(@PathVariable Long id) {
        redaction.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    /** Sert à l'interface pour vérifier un identifiant : 200 si le compte est enseignant, 401 sinon. */
    @GetMapping("/moi")
    java.util.Map<String, String> moi(java.security.Principal compte) {
        return java.util.Map.of("nom", compte.getName());
    }
}
