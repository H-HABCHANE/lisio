import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ajouterIdentifiants, basic, Lecon } from './api';
import { App } from './app';

const LECON: Lecon = { id: 7, slug: 'partage', titre: 'Partage', contenu: 'Texte', ordre: 2, minutes: 1 };

describe('Espace enseignant', () => {
  let page: ComponentFixture<App>;
  let http: HttpTestingController;
  const racine = () => page.nativeElement as HTMLElement;
  const bouton = (texte: string) =>
    [...racine().querySelectorAll('button')].find((b) => b.textContent?.trim() === texte) as HTMLButtonElement;

  function ecrire(selecteur: string, valeur: string) {
    const champ = racine().querySelector(selecteur) as HTMLInputElement;
    champ.value = valeur;
    champ.dispatchEvent(new Event(champ.tagName === 'SELECT' ? 'change' : 'input'));
  }

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(withInterceptors([ajouterIdentifiants])), provideHttpClientTesting()],
    });
    page = TestBed.createComponent(App);
    http = TestBed.inject(HttpTestingController);
    await page.whenStable();
  });
  afterEach(() => http.verify());

  async function ouvrirChapitre() {
    ecrire('#mdp', 'secret');
    await page.whenStable();
    bouton('Se connecter').click();
    http.expectOne('/api/moi').flush({ nom: 'enseignant' });
    http.expectOne('/api/niveaux').flush([{ code: '6e', nom: 'Sixième', cycle: 'college' }]);
    await page.whenStable();
    ecrire('#niveau', '6e');
    http.expectOne('/api/niveaux/6e/chapitres').flush([{ id: 3, slug: 'fractions', titre: 'Les fractions' }]);
    await page.whenStable();
    ecrire('#chapitre', '3');
    http.expectOne('/api/chapitres/3/lecons').flush([LECON]);
    await page.whenStable();
  }

  it('refuse un mauvais mot de passe et ne garde rien', async () => {
    ecrire('#mdp', 'faux');
    await page.whenStable();
    bouton('Se connecter').click();
    http.expectOne('/api/moi').flush(null, { status: 401, statusText: 'Unauthorized' });
    await page.whenStable();
    expect(racine().querySelector('[role=alert]')?.textContent).toContain('Mot de passe refusé');
    expect(racine().querySelector('#niveau')).toBeNull();
  });

  it('envoie une nouvelle leçon avec les identifiants et la range à sa place', async () => {
    await ouvrirChapitre();
    ecrire('#titre', 'Intro');
    ecrire('#contenu', 'Début');
    await page.whenStable();
    bouton('Enregistrer').click();
    const appel = http.expectOne({ method: 'POST', url: '/api/chapitres/3/lecons' });
    expect(appel.request.headers.get('Authorization')).toBe(basic('enseignant', 'secret'));
    expect(appel.request.body).toEqual({ titre: 'Intro', contenu: 'Début' });
    appel.flush({ ...LECON, id: 8, titre: 'Intro', ordre: 1 });
    await page.whenStable();
    expect([...racine().querySelectorAll('li span')].map((s) => s.textContent?.split(' ')[0])).toEqual(['Intro', 'Partage']);
  });

  it('montre la raison du refus et garde le texte saisi', async () => {
    await ouvrirChapitre();
    bouton('Modifier').click();
    await page.whenStable();
    ecrire('#contenu', 'Soit \\(x');
    await page.whenStable();
    bouton('Enregistrer').click();
    http.expectOne({ method: 'PUT', url: '/api/lecons/7' })
      .flush({ detail: 'formule non fermée' }, { status: 422, statusText: 'Unprocessable Content' });
    await page.whenStable();
    expect(racine().querySelector('[role=alert]')?.textContent).toContain('formule non fermée');
    expect((racine().querySelector('#contenu') as HTMLTextAreaElement).value).toBe('Soit \\(x');
  });

  it('ne supprime qu\'après confirmation', async () => {
    await ouvrirChapitre();
    bouton('Supprimer').click();
    await page.whenStable();
    http.expectNone({ method: 'DELETE' });
    bouton('Confirmer la suppression').click();
    http.expectOne({ method: 'DELETE', url: '/api/lecons/7' }).flush(null);
    await page.whenStable();
    expect(racine().textContent).toContain('Aucune leçon');
  });

  it('oublie les identifiants à la déconnexion', async () => {
    await ouvrirChapitre();
    bouton('Se déconnecter').click();
    await page.whenStable();
    expect(racine().querySelector('#mdp')).not.toBeNull();
    expect(racine().querySelector('ul')).toBeNull();
  });

  it('accepte un mot de passe accentué', () => expect(basic('a', 'é')).toBe('Basic YTrDqQ=='));
});
