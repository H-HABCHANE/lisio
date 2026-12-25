import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { Api, Chapitre, Lecon, Niveau, raison, Session } from './api';

@Component({
  selector: 'app-root',
  imports: [ReactiveFormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(Api);
  private readonly fb = inject(FormBuilder).nonNullable;
  protected readonly session = inject(Session);

  protected readonly niveaux = signal<Niveau[]>([]);
  protected readonly chapitres = signal<Chapitre[]>([]);
  protected readonly lecons = signal<Lecon[]>([]);
  protected readonly chapitre = signal<number | null>(null);
  protected readonly enCours = signal<Lecon | null>(null); // leçon modifiée ; null : nouvelle leçon
  protected readonly aSupprimer = signal<number | null>(null);
  protected readonly occupe = signal(false);
  protected readonly erreur = signal('');
  protected readonly info = signal('');

  protected readonly connexion = this.fb.group({ motDePasse: ['', Validators.required] });
  protected readonly saisie = this.fb.group({
    titre: ['', [Validators.required, Validators.maxLength(150)]],
    contenu: ['', [Validators.required, Validators.maxLength(20000)]],
  });

  protected connecter(): void {
    this.lancer(this.api.connecter(this.connexion.getRawValue().motDePasse), () => {
      this.connexion.reset();
      this.lancer(this.api.niveaux(), (n) => this.niveaux.set(n));
    });
  }

  protected deconnecter(): void {
    this.session.entete.set(null);
    this.choisirNiveau('');
  }

  protected choisirNiveau(code: string): void {
    this.chapitres.set([]);
    this.choisirChapitre(null);
    if (code) this.lancer(this.api.chapitres(code), (c) => this.chapitres.set(c));
  }

  protected choisirChapitre(id: number | null): void {
    this.chapitre.set(id);
    this.lecons.set([]);
    this.nouvelle();
    if (id !== null) this.lancer(this.api.lecons(id), (l) => this.lecons.set(l));
  }

  protected nouvelle(): void {
    this.enCours.set(null);
    this.aSupprimer.set(null);
    this.saisie.reset();
  }

  protected modifier(lecon: Lecon): void {
    this.enCours.set(lecon);
    this.saisie.setValue({ titre: lecon.titre, contenu: lecon.contenu });
  }

  protected enregistrer(): void {
    const chapitre = this.chapitre();
    if (chapitre === null || this.saisie.invalid || this.occupe()) return;
    const lecon = this.enCours();
    const valeurs = this.saisie.getRawValue();
    // En cas de refus, la saisie reste à l'écran : rien n'est perdu
    this.lancer(
      lecon ? this.api.modifier(lecon.id, valeurs) : this.api.creer(chapitre, valeurs),
      (recue) => {
        this.lecons.update((l) =>
          [...l.filter((x) => x.id !== recue.id), recue].sort((a, b) => a.ordre - b.ordre),
        );
        this.nouvelle();
        this.info.set(`« ${recue.titre} » est enregistrée.`);
      },
    );
  }

  protected supprimer(lecon: Lecon): void {
    this.lancer(this.api.supprimer(lecon.id), () => {
      this.lecons.update((l) => l.filter((x) => x.id !== lecon.id));
      this.nouvelle();
      this.info.set(`« ${lecon.titre} » est supprimée.`);
    });
  }

  private lancer<T>(appel: Observable<T>, suite: (valeur: T) => void): void {
    this.erreur.set('');
    this.info.set('');
    this.occupe.set(true);
    appel.subscribe({
      next: (v) => {
        this.occupe.set(false);
        suite(v);
      },
      error: (e: HttpErrorResponse) => {
        this.occupe.set(false);
        this.erreur.set(raison(e));
      },
    });
  }
}
