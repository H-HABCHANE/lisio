package fr.lisio.contenu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Un chapitre d'un niveau (ex. « Fractions » en 6e). */
@Entity
public class Chapitre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Plusieurs chapitres pour un niveau ; LAZY : le niveau n'est lu en base que si on s'en sert
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "niveau_id")
    private Niveau niveau;

    @Column(nullable = false)
    private String slug; // dans les URL : « fractions »

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false)
    private short ordre;

    protected Chapitre() {
    }

    public Chapitre(Niveau niveau, String slug, String titre, short ordre) {
        this.niveau = niveau;
        this.slug = slug;
        this.titre = titre;
        this.ordre = ordre;
    }

    public Long getId() {
        return id;
    }

    public Niveau getNiveau() {
        return niveau;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitre() {
        return titre;
    }

    public short getOrdre() {
        return ordre;
    }
}
