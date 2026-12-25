"""Agent local qui écrit des tests JUnit pour une classe Java, les compile, les lance et se corrige.

    python agent-tests/agent_tests.py src/main/java/fr/lisio/redaction/Slug.java

Le modèle (Qwen3-4B, serveur llama.cpp) tourne sur ce PC : le code ne sort pas de la machine. Le code écrit par le
modèle n'est jamais exécuté directement : il tourne dans un conteneur sans réseau, sans droits et en lecture seule.
L'agent ne modifie pas le dépôt : il écrit une proposition dans agent-tests/propositions/, à relire par un développeur.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import shutil
import subprocess
import tempfile
import urllib.request
import xml.etree.ElementTree as ET
from dataclasses import asdict, dataclass, field
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
SOURCES = RACINE / "src/main/java"
OUTILS = RACINE / "agent-tests/outils"
IMAGE = "eclipse-temurin:25-jdk-alpine"
SERVEUR = os.environ.get("AGENT_LLM", "http://127.0.0.1:8081/v1/chat/completions")
CORRECTIONS = 2  # nombre maximal d'allers-retours après la première version

# Un test unitaire n'a besoin de rien de tout cela. Le conteneur protège déjà : ce contrôle évite surtout les tests absurdes.
INTERDIT = re.compile(r"\b(Runtime|ProcessBuilder|System\s*\.\s*exit|java\.(io|net|nio)|reflect|Thread|ClassLoader)\b")

CONSIGNE = """Tu écris des tests unitaires Java 25 avec JUnit Jupiter et AssertJ (assertThat, assertThatThrownBy).
Règles :
- une seule classe, nommée {test}, dans le package {package} ;
- 4 à 6 méthodes @Test de 1 à 3 lignes, sans commentaire ;
- couvre les cas normaux, les limites et les erreurs visibles dans le code ;
- chaque test utilise une entrée différente : pas deux fois le même cas ;
- calcule chaque valeur attendue en suivant le code ligne par ligne ;
- dans une chaîne Java, un antislash s'écrit \\\\ ;
- pas de Mockito, pas de Spring, pas de fichier, pas de réseau.
Réponds uniquement avec le fichier Java complet dans un bloc ```java."""


@dataclass
class Essai:
    compile: bool = False
    tests: int = 0
    reussis: int = 0
    erreurs: str = ""
    echecs: dict[str, str] = field(default_factory=dict)
    mutants: int = 0
    detectes: int = 0
    survivants: list[str] = field(default_factory=list)  # erreurs ajoutées exprès qu'aucun test ne voit


def package(source: str) -> str:
    return re.search(r"^package ([\w.]+);", source, re.M)[1]


def extraire(reponse: str) -> str:
    """Le code du dernier bloc ```java ; un bloc jamais refermé (réponse coupée) est pris tel quel."""
    reponse = re.sub(r"<think>.*?</think>", "", reponse, flags=re.S)
    blocs = re.findall(r"```(?:java)?\s*\n(.*?)(?:```|\Z)", reponse, re.S)
    return (blocs[-1] if blocs else reponse).strip() + "\n"


def demander(messages: list[dict], graine: int) -> str:
    corps = {"messages": messages, "temperature": 0.3, "seed": graine, "max_tokens": 1100,
             "chat_template_kwargs": {"enable_thinking": False}}
    requete = urllib.request.Request(SERVEUR, json.dumps(corps).encode(), {"Content-Type": "application/json"})
    with urllib.request.urlopen(requete, timeout=900) as r:
        return json.load(r)["choices"][0]["message"]["content"]


def conteneur(dossier: Path, commande: str, delai: int = 120) -> subprocess.CompletedProcess:
    nom = f"agent-tests-{dossier.name}"
    try:
        return subprocess.run(
            ["docker", "run", "--rm", "--name", nom, "--network", "none", "--read-only", "--tmpfs", "/tmp",
             "--cap-drop", "ALL", "--security-opt", "no-new-privileges", "--memory", "1g", "--cpus", "2",
             "--pids-limit", "256", "--user", f"{os.getuid()}:{os.getgid()}",
             "-v", f"{dossier}:/w", "-v", f"{SOURCES}:/src:ro", "-v", f"{OUTILS}:/outils:ro", "-w", "/w", IMAGE,
             "sh", "-c", commande], capture_output=True, text=True, timeout=delai)
    except subprocess.TimeoutExpired:  # boucle infinie dans un test
        subprocess.run(["docker", "kill", nom], capture_output=True)
        return subprocess.CompletedProcess([], 124, "", "délai dépassé")


def lire_junit(xml: str) -> tuple[int, dict[str, str]]:
    """Nombre de tests exécutés, et message de chaque méthode en échec."""
    cas = [c for c in ET.fromstring(xml).iter("testcase") if c.find("skipped") is None]
    echecs = {}
    for c in cas:
        for e in (*c.findall("failure"), *c.findall("error")):
            methode = re.match(r"\w+", c.get("name"))[0]
            echecs[methode] = " ".join((e.get("message") or e.get("type") or "").split())[:300]
    return len(cas), echecs


# Descriptions de PIT, dites comme une consigne de test
CONSIGNES = (
    (r"changed conditional boundary", "teste la valeur exacte de la limite"),
    (r"with false$", "teste une entrée qui rend cette condition vraie"),
    (r"with true$", "teste une entrée qui rend cette condition fausse"),
    (r"negated conditional", "teste une entrée qui rend cette condition vraie, et une autre fausse"),
    (r"replaced .*return|removed call|[Rr]eplaced .* with|[Cc]hanged increment", "vérifie la valeur exacte obtenue"),
)


def decrire(mutants: list[ET.Element], source: str) -> list[str]:
    """Une ligne par endroit du code mal testé, avec le code concerné : c'est ce que le modèle sait exploiter."""
    lignes = source.splitlines()
    par_ligne: dict[int, str] = {}
    for m in mutants:
        description = m.findtext("description")
        consigne = next((c for motif, c in CONSIGNES if re.search(motif, description)), description)
        par_ligne.setdefault(int(m.findtext("lineNumber")), consigne)
    return [f"ligne `{lignes[n - 1].strip()}` : {d}" for n, d in sorted(par_ligne.items())]


def ecarter(code: str, methodes: dict[str, str]) -> str:
    """Désactive les tests en échec au lieu de les effacer : l'un d'eux montre peut-être un vrai défaut."""
    for m in methodes:
        code = re.sub(rf"((?:public\s+)?void\s+{re.escape(m)}\s*\()",
                      r'@org.junit.jupiter.api.Disabled("en échec : à examiner") \1', code, count=1)
    return code


def verifier(fichier: Path, code: str) -> Essai:
    """Compile et lance les tests, puis compte les erreurs ajoutées exprès (mutants) que les tests réussis détectent."""
    source = fichier.read_text()
    pkg, test = package(source), fichier.stem + "TestIA"
    essai = Essai()
    if trouve := INTERDIT.search(code):
        essai.erreurs = f"utilisation interdite dans un test unitaire : {trouve[0]}"
        return essai
    if not re.search(rf"\bclass {test}\b", code) or f"package {pkg};" not in code:
        essai.erreurs = f"la classe doit s'appeler {test} et être dans le package {pkg}"
        return essai
    with tempfile.TemporaryDirectory(prefix="t") as d:
        w = Path(d)
        (w / f"{test}.java").write_text(code)
        cible = "/src/" + str(fichier.resolve().relative_to(SOURCES))
        compiler = "mkdir -p c t && javac -proc:none -d c -cp '/outils/*' --source-path /src {0} && " \
                   "javac -proc:none -d t -cp 'c:/outils/*' {1}.java"
        r = conteneur(w, compiler.format(cible, test))
        if r.returncode:
            essai.erreurs = "\n".join((r.stderr or r.stdout).splitlines()[:25])
            return essai
        essai.compile = True
        lancer = "java -cp 'c:t:/outils/*' org.junit.platform.console.ConsoleLauncher execute --disable-banner " \
                 f"--details none -c {pkg}.{test} --reports-dir r"
        r = conteneur(w, lancer)
        rapport = w / "r/TEST-junit-jupiter.xml"
        if not rapport.exists():
            essai.erreurs = (r.stderr or r.stdout or "aucun résultat")[:1500]
            return essai
        essai.tests, essai.echecs = lire_junit(rapport.read_text())
        essai.reussis = essai.tests - len(essai.echecs)
        if essai.reussis > 0:
            (w / f"{test}.java").write_text(ecarter(code, essai.echecs))
            pit = "java -cp 'c:t:/outils/*' org.pitest.mutationtest.commandline.MutationCoverageReport --reportDir m " \
                  f"--targetClasses {pkg}.{fichier.stem} --targetTests {pkg}.{test} --sourceDirs /src " \
                  "--outputFormats XML --timestampedReports=false --threads 2 --mutators STRONGER"
            r = conteneur(w, f"rm -rf t && {compiler.format(cible, test)} && {pit}", 300)
            if not (w / "m/mutations.xml").exists():
                raise RuntimeError("la mesure par mutation a échoué : " + (r.stderr or r.stdout)[-1500:])
            mutants = list(ET.parse(w / "m/mutations.xml").getroot().iter("mutation"))
            essai.mutants = len(mutants)
            essai.detectes = sum(m.get("detected") == "true" for m in mutants)
            essai.survivants = decrire([m for m in mutants if m.get("detected") != "true"], source)
    return essai


def ecrire_tests(fichier: Path, graine: int = 1) -> list[tuple[str, Essai]]:
    """Toutes les versions proposées, de la première à la dernière, avec leur résultat."""
    source = fichier.read_text()
    test = fichier.stem + "TestIA"
    messages = [{"role": "system", "content": CONSIGNE.format(test=test, package=package(source))},
                {"role": "user", "content": f"Classe à tester :\n```java\n{source}```"}]
    versions = []
    for _ in range(1 + CORRECTIONS):
        code = extraire(demander(messages, graine))
        essai = verifier(fichier, code)
        versions.append((code, essai))
        if essai.tests and not essai.echecs and not essai.survivants:
            break
        if essai.tests and not essai.echecs:
            retour = ("Tous les tests réussissent, mais ces lignes ne sont pas assez testées. Ajoute un test pour chacune :\n"
                      + "\n".join(f"- {x}" for x in essai.survivants[:6])
                      + "\nGarde les autres tests utiles et supprime ceux qui se répètent.")
        elif essai.erreurs or not essai.tests:
            retour = f"Ce fichier ne convient pas :\n{essai.erreurs or 'aucun test trouvé'}"
        else:
            retour = "Ces tests échouent. Le code testé est la référence : corrige la valeur attendue.\n" + "\n".join(
                f"- {m} : {e}" for m, e in essai.echecs.items())
        # Seule la dernière version est gardée dans la conversation : le contexte du modèle reste court
        messages = messages[:2] + [{"role": "assistant", "content": f"```java\n{code}```"},
                                   {"role": "user", "content": retour + "\nRenvoie le fichier complet corrigé."}]
    return versions


def meilleure(versions: list[tuple[str, Essai]]) -> tuple[str, Essai]:
    """Une correction peut dégrader : on garde la version qui détecte le plus d'erreurs (la première si égalité)."""
    return max(versions, key=lambda v: (v[1].detectes, v[1].reussis))


def main() -> None:
    p = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    p.add_argument("classe", type=Path)
    p.add_argument("--graine", type=int, default=1)
    a = p.parse_args()
    if shutil.which("docker") is None or not any(OUTILS.glob("*.jar")):
        raise SystemExit("Docker et les outils sont nécessaires : voir agent-tests/README.md")
    versions = ecrire_tests(a.classe, a.graine)
    code, essai = meilleure(versions)
    print(json.dumps({"versions": len(versions), **asdict(essai)}, ensure_ascii=False, indent=2))
    if not essai.reussis:
        raise SystemExit("Aucun test utilisable : rien n'est proposé.")
    sortie = RACINE / "agent-tests/propositions" / f"{a.classe.stem}TestIA.java"
    sortie.parent.mkdir(exist_ok=True)
    sortie.write_text(ecarter(code, essai.echecs))
    print(f"Proposition à relire : {sortie.relative_to(RACINE)}")


if __name__ == "__main__":
    main()
