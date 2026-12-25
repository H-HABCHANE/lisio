package fr.lisio.api;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import fr.lisio.contenu.Chapitre;
import fr.lisio.contenu.ChapitreRepository;
import fr.lisio.contenu.Lecon;
import fr.lisio.contenu.LeconRepository;
import fr.lisio.contenu.Niveau;
import fr.lisio.contenu.NiveauRepository;
import fr.lisio.redaction.Formules;
import fr.lisio.redaction.Ordre;
import fr.lisio.redaction.Slug;

/** Règles de rédaction des leçons : formules bien fermées, titre unique dans le chapitre, place libre. */
@Service
@Transactional(readOnly = true)
class RedactionService {

    private final NiveauRepository niveaux;
    private final ChapitreRepository chapitres;
    private final LeconRepository lecons;

    RedactionService(NiveauRepository niveaux, ChapitreRepository chapitres, LeconRepository lecons) {
        this.niveaux = niveaux;
        this.chapitres = chapitres;
        this.lecons = lecons;
    }

    List<Niveau> niveaux() {
        return niveaux.findAllByOrderByOrdreAsc();
    }

    List<Chapitre> chapitres(String codeNiveau) {
        if (niveaux.findByCode(codeNiveau).isEmpty()) {
            throw new ResponseStatusException(NOT_FOUND, "niveau inconnu");
        }
        return chapitres.findByNiveauCodeOrderByOrdreAsc(codeNiveau);
    }

    List<Lecon> lecons(Long chapitreId) {
        trouverChapitre(chapitreId);
        return lecons.findByChapitreIdOrderByOrdreAsc(chapitreId);
    }

    @Transactional
    Lecon creer(Long chapitreId, String titre, String contenu) {
        Chapitre chapitre = trouverChapitre(chapitreId);
        verifierFormules(contenu);
        String slug;
        try {
            slug = Slug.depuis(titre);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(UNPROCESSABLE_CONTENT, e.getMessage());
        }
        if (lecons.findByChapitreIdAndSlug(chapitreId, slug).isPresent()) {
            throw new ResponseStatusException(CONFLICT, "une leçon de ce chapitre porte déjà ce titre");
        }
        short ordre = Ordre.premierLibre(lecons.findByChapitreIdOrderByOrdreAsc(chapitreId).stream()
                .map(Lecon::getOrdre).toList());
        return lecons.save(new Lecon(chapitre, slug, titre.strip(), contenu, ordre));
    }

    @Transactional
    Lecon modifier(Long id, String titre, String contenu) {
        verifierFormules(contenu);
        Lecon lecon = trouverLecon(id);
        lecon.modifier(titre.strip(), contenu); // enregistré par Hibernate à la fin de la transaction
        return lecon;
    }

    @Transactional
    void supprimer(Long id) {
        lecons.delete(trouverLecon(id));
    }

    private static void verifierFormules(String contenu) {
        Formules.probleme(contenu).ifPresent(p -> {
            throw new ResponseStatusException(UNPROCESSABLE_CONTENT, p);
        });
    }

    private Chapitre trouverChapitre(Long id) {
        return chapitres.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "chapitre inconnu"));
    }

    private Lecon trouverLecon(Long id) {
        return lecons.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "leçon inconnue"));
    }
}
