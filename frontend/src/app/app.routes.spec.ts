import { Location } from '@angular/common';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { answerSettings, loginUrl, setUpApp, signIn } from './testing/auth-testing';

const APPRENTICE_PAGES = ['tableau-de-bord', 'passeport', 'preuves', 'parametres'].map((p) => `/alternant/${p}`);
const VALIDATOR_PAGES = ['tableau-de-bord', 'preuves-a-valider', 'alternants', 'historique', 'parametres'].map(
  (p) => `/validateur/${p}`,
);
const VALIDATOR_ROLES = [
  ['TUTEUR', 'Tuteur entreprise'],
  ['REFERENT_M2I', 'Référent M2i'],
  ['REFERENT_MAALSI', 'Référent MAALSI'],
  ['RESPONSABLE_PEDAGOGIQUE', 'Responsable pédagogique'],
];

describe('Screens of each role', () => {
  let leaveTo: ReturnType<typeof setUpApp>['leaveTo'];
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    ({ leaveTo } = setUpApp());
    harness = await RouterTestingHarness.create();
  });

  const page = () => harness.fixture.nativeElement as HTMLElement;

  async function expectAccessDenied(url: string): Promise<void> {
    await harness.navigateByUrl(url);
    expect(page().querySelector('h1')?.textContent, url).toBe('Accès refusé');
    expect(page().querySelector('app-sidebar'), url).toBeNull();
  }

  it('asks a visitor to sign in before showing anything', async () => {
    void harness.navigateByUrl('/validateur/historique').catch(() => undefined);
    await answerSettings();
    await loginUrl(leaveTo);
    expect(page().querySelector('app-sidebar')).toBeNull();
  });

  it('gives an apprentice the apprentice menu, without validation', async () => {
    signIn('APPRENTICE', ['ALTERNANT']);
    await harness.navigateByUrl('/');

    expect(TestBed.inject(Router).url).toBe('/alternant/tableau-de-bord');
    const menu = page().querySelector('app-sidebar')!.textContent;
    expect(menu).toContain('Mon passeport');
    expect(menu).toContain('Mes preuves');
    expect(menu).toContain('Alice Martin');
    expect(menu).not.toContain('Preuves à valider');
    expect(page().querySelector('h1')?.textContent).toBe('Bonjour Alice,');
  });

  it.each(VALIDATOR_ROLES)('gives %s the validator menu, without the passport', async (role, label) => {
    signIn('VALIDATOR', [role]);
    await harness.navigateByUrl('/');

    expect(TestBed.inject(Router).url).toBe('/validateur/tableau-de-bord');
    const menu = page().querySelector('app-sidebar')!.textContent;
    expect(menu).toContain('Preuves à valider');
    expect(menu).not.toContain('Mon passeport');
    expect(menu).not.toContain('Mes preuves');
    expect(page().querySelector('.role-badge')?.textContent).toBe(label);
  });

  it('refuses every validator page to an apprentice', async () => {
    signIn('APPRENTICE', ['ALTERNANT']);
    for (const url of VALIDATOR_PAGES) {
      await expectAccessDenied(url);
    }
  });

  it('refuses every apprentice page to a validator', async () => {
    signIn('VALIDATOR', ['TUTEUR']);
    for (const url of APPRENTICE_PAGES) {
      await expectAccessDenied(url);
    }
  });

  it('keeps the requested address and offers a way back', async () => {
    signIn('APPRENTICE', ['ALTERNANT']);
    await harness.navigateByUrl('/alternant/preuves');
    await expectAccessDenied('/validateur/historique');

    expect(TestBed.inject(Location).path()).toBe('/validateur/historique');
    expect(page().querySelector('a')?.getAttribute('href')).toBe('/alternant/tableau-de-bord');
  });

  it('tells a user without a Passeport role, who can only sign out', async () => {
    signIn(null, ['PORTEUR']);
    for (const url of ['/', ...APPRENTICE_PAGES, ...VALIDATOR_PAGES]) {
      await expectAccessDenied(url);
    }
    expect(page().textContent).toContain("n'a pas accès au Passeport Digital");
    expect(page().querySelector('a')).toBeNull();
    page().querySelector('button')!.click();
    expect(leaveTo).toHaveBeenCalledOnce();
  });

  it('asks to sign in when the browser restores the denied page after a logout', async () => {
    void harness.navigateByUrl('/acces-refuse').catch(() => undefined);
    await answerSettings();
    await loginUrl(leaveTo);
    expect(page().querySelector('h1')).toBeNull();
  });

  it('restarts the login when the token expires between two pages', async () => {
    signIn('APPRENTICE', ['ALTERNANT']);
    await harness.navigateByUrl('/alternant/preuves');
    signIn('APPRENTICE', ['ALTERNANT'], { expiresAt: Date.now() - 1 });
    void harness.navigateByUrl('/alternant/passeport').catch(() => undefined);
    await answerSettings();
    await loginUrl(leaveTo);
  });
});
