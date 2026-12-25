package fr.lisio.redaction;

import java.text.Normalizer;
import java.util.Locale;

/** Transforme un titre en morceau d'URL : « Théorème de Pythagore » devient « theoreme-de-pythagore ». */
public final class Slug {

    static final int LONGUEUR_MAX = 80; // comme la colonne « slug » en base

    private Slug() {
    }

    public static String depuis(String titre) {
        if (titre == null) {
            throw new IllegalArgumentException("titre absent");
        }
        String sansAccents = Normalizer.normalize(titre.replace("œ", "oe").replace("Œ", "oe"), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = sansAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (slug.length() > LONGUEUR_MAX) {
            slug = slug.substring(0, LONGUEUR_MAX).replaceAll("-$", "");
        }
        if (slug.isEmpty()) {
            throw new IllegalArgumentException("le titre doit contenir une lettre ou un chiffre");
        }
        return slug;
    }
}
