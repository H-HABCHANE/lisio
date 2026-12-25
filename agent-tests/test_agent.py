"""Tests de l'agent lui-même. Ni modèle ni Docker : python -m unittest discover agent-tests"""

import subprocess
import unittest
from pathlib import Path
from unittest import mock

import agent_tests as a
from evaluer import bilan

SLUG = a.SOURCES / "fr/lisio/redaction/Slug.java"
BON = "package fr.lisio.redaction;\nclass SlugTestIA {}\n"


class AgentTest(unittest.TestCase):
    def test_extrait_le_dernier_bloc_meme_coupe(self):
        self.assertEqual(a.extraire("<think>```java\nnon\n```</think>```java\nA\n```\nou\n```java\nB\n```"), "B\n")
        self.assertEqual(a.extraire("Voici :\n```java\nclass A {"), "class A {\n")

    def test_refuse_avant_toute_execution(self):
        with mock.patch.object(a, "conteneur") as conteneur:
            for code in (BON + "Runtime.getRuntime()", BON + "System . exit(0)", BON + "java.nio.file.Files",
                         BON.replace("SlugTestIA", "Autre"), BON.replace("redaction", "ailleurs")):
                e = a.verifier(SLUG, code)
                self.assertFalse(e.compile)
                self.assertTrue(e.erreurs)
            conteneur.assert_not_called()

    def test_le_conteneur_est_isole(self):
        with mock.patch.object(a.subprocess, "run") as run:
            a.conteneur(Path("/tmp/x"), "true")
        commande = " ".join(run.call_args[0][0])
        for option in ("--network none", "--read-only", "--cap-drop ALL", "/src:ro", "/outils:ro", "--memory 1g"):
            self.assertIn(option, commande)

    def test_un_test_sans_fin_est_arrete(self):
        sorties = [subprocess.TimeoutExpired("docker", 1), None]
        with mock.patch.object(a.subprocess, "run", side_effect=sorties) as run:
            self.assertEqual(a.conteneur(Path("/tmp/x"), "true").returncode, 124)
        self.assertEqual(run.call_args[0][0][:2], ["docker", "kill"])

    def test_lit_les_echecs_junit(self):
        n, echecs = a.lire_junit('<testsuite><testcase name="un()"/><testcase name="deux()"><failure message="a\n b"/>'
                                 '</testcase><testcase name="trois()"><skipped/></testcase></testsuite>')
        self.assertEqual((n, echecs), (2, {"deux": "a b"}))

    def test_ecarte_sans_effacer(self):
        code = a.ecarter("@Test\nvoid un() {}\n@Test\npublic void deux() {}", {"deux": "x"})
        self.assertIn("void un() {}", code)
        self.assertRegex(code, r'Disabled\("en échec : à examiner"\) public void deux\(\) \{\}')

    def deroule(self, essais):
        with mock.patch.object(a, "demander", return_value=BON) as demander, \
                mock.patch.object(a, "verifier", side_effect=essais):
            return a.ecrire_tests(SLUG), demander

    def test_s_arrete_des_que_tout_est_vert(self):
        versions, _ = self.deroule([a.Essai(erreurs="non"), a.Essai(True, 3, 3)])
        self.assertEqual(len(versions), 2)

    def test_abandonne_apres_deux_corrections_et_montre_l_erreur(self):
        versions, demander = self.deroule([a.Essai(True, 2, 1, echecs={"m": "attendu 3"})] * 3)
        self.assertEqual(len(versions), 3)
        messages = demander.call_args[0][0]
        self.assertIn("attendu 3", messages[-1]["content"])
        self.assertEqual(len(messages), 4)

    def test_garde_la_meilleure_version(self):
        v = [("a", a.Essai(True, 9, 9, detectes=3)), ("b", a.Essai(True, 4, 4, detectes=6)), ("c", a.Essai())]
        self.assertEqual(a.meilleure(v)[0], "b")

    def test_des_tests_verts_mais_faibles_sont_renvoyes_au_modele(self):
        faible = a.Essai(True, 3, 3, mutants=2, detectes=1, survivants=["ligne `x++` : retiré"])
        versions, demander = self.deroule([faible, a.Essai(True, 3, 3, mutants=2, detectes=2)])
        self.assertEqual(len(versions), 2)
        self.assertIn("ligne `x++` : retiré", demander.call_args[0][0][-1]["content"])

    def test_decrit_une_fois_chaque_ligne_mal_testee(self):
        m = "<mutation><lineNumber>2</lineNumber><description>{}</description></mutation>"
        mutants = list(a.ET.fromstring(f"<m>{m.format('changed conditional boundary')}{m.format('deux')}</m>"))
        self.assertEqual(a.decrire(mutants, "a\n  b;\n"), ["ligne `b;` : teste la valeur exacte de la limite"])

    def test_un_fichier_qui_ne_compile_pas_rate_tous_ses_mutants(self):
        vide = {"classe": "A", "echecs": {}, "compile": False, "tests": 0, "reussis": 0, "detectes": 0, "mutants": 0,
                "etape": "premier"}
        bon = {**vide, "compile": True, "tests": 4, "reussis": 4, "detectes": 8, "mutants": 10, "etape": "final"}
        self.assertEqual((bilan([vide, bon], "premier")["detectes"], bilan([vide, bon], "premier")["mutants"]), (0, 10))
        b = bilan([{**vide, "etape": "final"}, bon], "final")
        self.assertEqual((b["detectes"], b["mutants"], b["tous_verts"], b["compilent"]), (8, 20, 1, 1))


if __name__ == "__main__":
    unittest.main()
