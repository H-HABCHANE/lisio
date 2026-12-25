package fr.lisio.redaction;

import java.util.Optional;

/** Vérifie les formules LaTeX d'une leçon avant de l'enregistrer : une formule mal fermée s'affiche en texte brut. */
public final class Formules {

    private Formules() {
    }

    /** Le premier problème trouvé, ou rien si le texte est correct. */
    public static Optional<String> probleme(String texte) {
        char ouverte = 0; // '(' pour \( ... \), '[' pour \[ ... \], 0 hors d'une formule
        int accolades = 0;
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if (c == '\\' && i + 1 < texte.length()) {
                char suivant = texte.charAt(++i); // le caractère après \ est lu avec lui : \{ n'ouvre pas d'accolade
                if (suivant == '(' || suivant == '[') {
                    if (ouverte != 0) {
                        return Optional.of("formule ouverte dans une autre formule");
                    }
                    ouverte = suivant;
                } else if (suivant == ')' || suivant == ']') {
                    if (ouverte != (suivant == ')' ? '(' : '[')) {
                        return Optional.of("formule fermée sans être ouverte");
                    }
                    if (accolades != 0) {
                        return Optional.of("accolade non fermée");
                    }
                    ouverte = 0;
                }
            } else if (ouverte != 0 && c == '{') {
                accolades++;
            } else if (ouverte != 0 && c == '}') {
                if (--accolades < 0) {
                    return Optional.of("accolade fermée sans être ouverte");
                }
            }
        }
        return ouverte == 0 ? Optional.empty() : Optional.of("formule non fermée");
    }
}
