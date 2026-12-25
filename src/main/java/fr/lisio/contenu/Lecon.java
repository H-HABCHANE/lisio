package fr.lisio.contenu;

import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Une leçon d'un chapitre : son texte contient des formules en LaTeX, affichées par KaTeX. */
@Entity
public class Lecon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chapitre_id")
    private Chapitre chapitre;

    @Column(nullable = false)
    private String slug;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false, columnDefinition = "text") // TEXT en base : pas de limite de longueur
    private String contenu;

    @Column(nullable = false)
    private short ordre;

    protected Lecon() {
    }

    public Lecon(Chapitre chapitre, String slug, String titre, String contenu, short ordre) {
        this.chapitre = chapitre;
        this.slug = slug;
        this.titre = titre;
        this.contenu = contenu;
        this.ordre = ordre;
    }

    public Long getId() {
        return id;
    }

    public Chapitre getChapitre() {
        return chapitre;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitre() {
        return titre;
    }

    public String getContenu() {
        return contenu;
    }

    public short getOrdre() {
        return ordre;
    }

    /** Remplace le titre et le texte. Le slug ne change pas : les liens déjà partagés restent valables. */
    public void modifier(String titre, String contenu) {
        this.titre = titre;
        this.contenu = contenu;
    }

    /** Le contenu découpé en paragraphes (séparés par une ligne vide), affichés sans HTML brut : pas d'injection. */
    public List<String> getParagraphes() {
        return List.of(contenu.strip().split("\\n\\s*\\n"));
    }
}
