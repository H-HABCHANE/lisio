import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

export interface Niveau { code: string; nom: string; cycle: string; }
export interface Chapitre { id: number; slug: string; titre: string; }
export interface Lecon { id: number; slug: string; titre: string; contenu: string; ordre: number; minutes: number; }
export type Saisie = Pick<Lecon, 'titre' | 'contenu'>;

/** Identifiants gardés en mémoire seulement : fermer ou recharger la page déconnecte. */
@Injectable({ providedIn: 'root' })
export class Session {
  readonly entete = signal<string | null>(null);
}

/** Base64 d'un texte UTF-8 : btoa seul échoue sur un mot de passe accentué. */
export function basic(nom: string, motDePasse: string): string {
  return 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(`${nom}:${motDePasse}`)));
}

export const ajouterIdentifiants: HttpInterceptorFn = (requete, suite) => {
  const entete = inject(Session).entete();
  // Seulement vers notre API (adresse relative), jamais vers un autre site
  const interne = requete.url.startsWith('/api/');
  return suite(entete && interne && !requete.headers.has('Authorization')
    ? requete.clone({ setHeaders: { Authorization: entete } }) : requete);
};

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);

  connecter(motDePasse: string): Observable<{ nom: string }> {
    const entete = basic('enseignant', motDePasse);
    return this.http.get<{ nom: string }>('/api/moi', { headers: { Authorization: entete } })
      .pipe(tap(() => this.session.entete.set(entete)));
  }

  niveaux() { return this.http.get<Niveau[]>('/api/niveaux'); }
  chapitres(code: string) { return this.http.get<Chapitre[]>(`/api/niveaux/${encodeURIComponent(code)}/chapitres`); }
  lecons(chapitre: number) { return this.http.get<Lecon[]>(`/api/chapitres/${chapitre}/lecons`); }
  creer(chapitre: number, saisie: Saisie) { return this.http.post<Lecon>(`/api/chapitres/${chapitre}/lecons`, saisie); }
  modifier(id: number, saisie: Saisie) { return this.http.put<Lecon>(`/api/lecons/${id}`, saisie); }
  supprimer(id: number) { return this.http.delete<void>(`/api/lecons/${id}`); }
}

/** Le message à montrer : la raison donnée par l'API quand elle existe. */
export function raison(e: HttpErrorResponse): string {
  if (e.status === 0) return 'Le serveur ne répond pas.';
  if (e.status === 401) return 'Mot de passe refusé.';
  return e.error?.detail ?? `Erreur ${e.status}.`;
}
