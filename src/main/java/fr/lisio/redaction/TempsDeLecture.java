package fr.lisio.redaction;

/** Durée de lecture d'une leçon, en minutes : 150 mots par minute, et 10 secondes de plus par formule. */
public final class TempsDeLecture {

    static final int MOTS_PAR_MINUTE = 150;
    static final int SECONDES_PAR_FORMULE = 10;

    private TempsDeLecture() {
    }

    /** Arrondi à la minute supérieure ; 0 pour un texte vide. */
    public static int minutes(String texte) {
        if (texte == null || texte.isBlank()) {
            return 0;
        }
        int formules = compter(texte, "\\(") + compter(texte, "\\[");
        String sansFormules = texte.replaceAll("(?s)\\\\\\(.*?\\\\\\)|\\\\\\[.*?\\\\\\]", " ").strip();
        int mots = sansFormules.isEmpty() ? 0 : sansFormules.split("\\s+").length;
        int secondes = (int) Math.ceil(mots * 60.0 / MOTS_PAR_MINUTE) + formules * SECONDES_PAR_FORMULE;
        return (secondes + 59) / 60;
    }

    private static int compter(String texte, String motif) {
        int n = 0;
        for (int i = texte.indexOf(motif); i >= 0; i = texte.indexOf(motif, i + motif.length())) {
            n++;
        }
        return n;
    }
}
