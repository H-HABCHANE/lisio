package fr.lisio.contenu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Un niveau scolaire (CP, 6e, 2de...) : une ligne de la table « niveau » (créée par Flyway, migration V1). */
@Entity
public class Niveau {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // l'identifiant est donné par PostgreSQL
    private Long id;

    @Column(nullable = false, unique = true)
    private String code; // dans les URL : « 6e »

    @Column(nullable = false)
    private String nom; // affiché : « Sixième »

    @Column(nullable = false)
    private String cycle; // primaire, college ou lycee

    @Column(nullable = false)
    private short ordre; // SMALLINT en base

    protected Niveau() {
        // exigé par JPA, qui crée l'objet puis le remplit avec la ligne lue
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getNom() {
        return nom;
    }

    public String getCycle() {
        return cycle;
    }

    public short getOrdre() {
        return ordre;
    }
}
