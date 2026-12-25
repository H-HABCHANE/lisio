package fr.lisio.redaction;

import java.util.Collection;

/** Place d'une nouvelle leçon dans un chapitre. */
public final class Ordre {

    private Ordre() {
    }

    /** Le premier numéro libre à partir de 1 : une leçon supprimée laisse un trou, qui est réutilisé. */
    public static short premierLibre(Collection<Short> dejaPris) {
        for (int n = 1; n <= Short.MAX_VALUE; n++) {
            if (!dejaPris.contains((short) n)) {
                return (short) n;
            }
        }
        throw new IllegalStateException("chapitre plein");
    }
}
