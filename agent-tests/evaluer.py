"""Mesure l'agent : ce que valent ses tests du premier coup, puis après ses corrections.

    python agent-tests/evaluer.py            # environ 40 min sur CPU, écrit agent-tests/resultats.json

Slug et Ordre ont servi à régler la consigne : elles ne font pas partie de la mesure.
"""

import json
import time
from dataclasses import asdict

from agent_tests import RACINE, SOURCES, ecrire_tests, meilleure

MESURE = ("redaction/Formules", "redaction/TempsDeLecture", "contenu/Niveau", "contenu/Lecon")
GRAINES = (1, 2)
SORTIE = RACINE / "agent-tests/resultats.json"


def bilan(lignes: list[dict], etape: str) -> dict:
    """Un fichier qui ne compile pas ne détecte rien : ses mutants comptent comme manqués."""
    mutants = {}
    for e in lignes:  # les deux étapes : le même total sert aux deux
        mutants[e["classe"]] = max(mutants.get(e["classe"], 0), e["mutants"])
    essais = [e for e in lignes if e["etape"] == etape]
    total = sum(mutants[e["classe"]] for e in essais)
    return {"essais": len(essais), "compilent": sum(e["compile"] for e in essais),
            "tous_verts": sum(e["tests"] > 0 and not e["echecs"] for e in essais),
            "tests": sum(e["tests"] for e in essais), "reussis": sum(e["reussis"] for e in essais),
            "detectes": sum(e["detectes"] for e in essais), "mutants": total}


def main() -> None:
    lignes = []
    for classe in MESURE:
        for graine in GRAINES:
            debut = time.time()
            versions = ecrire_tests(SOURCES / f"fr/lisio/{classe}.java", graine)
            commun = {"classe": classe, "graine": graine, "versions": len(versions),
                      "secondes": round(time.time() - debut)}
            for etape, (code, essai) in (("premier", versions[0]), ("final", meilleure(versions))):
                lignes.append({**commun, "etape": etape, **asdict(essai), "code": code})
            print(classe, graine, {x["etape"]: (x["compile"], x["reussis"], x["tests"], x["detectes"], x["mutants"])
                                   for x in lignes[-2:]}, commun["secondes"], "s", flush=True)
            r = {etape: bilan(lignes, etape) for etape in ("premier", "final")}
            SORTIE.write_text(json.dumps({**r, "lignes": lignes}, ensure_ascii=False, indent=1) + "\n")
    print(json.dumps(r, indent=1))


if __name__ == "__main__":
    main()
