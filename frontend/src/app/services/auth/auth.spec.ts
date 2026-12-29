import { Location } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { SETTINGS, answerSettings, idToken, loginUrl, setUpApp, signIn } from '../../testing/auth-testing';
import { Auth } from './auth';
import { codeChallenge } from './pkce';
import { SessionStore } from './session-store';

describe('Login', () => {
  let leaveTo: ReturnType<typeof setUpApp>['leaveTo'];
  let http: HttpTestingController;

  beforeEach(() => {
    ({ leaveTo } = setUpApp());
    http = TestBed.inject(HttpTestingController);
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
  });

  afterEach(() => vi.restoreAllMocks());

  /** From the first visit to the login page: gives what bsf-auth receives. */
  async function startLogin(harness: RouterTestingHarness, url: string): Promise<URLSearchParams> {
    void harness.navigateByUrl(url).catch(() => undefined);
    await answerSettings();
    return (await loginUrl(leaveTo)).searchParams;
  }

  async function comeBack(harness: RouterTestingHarness, query: string): Promise<void> {
    await harness.navigateByUrl(`/callback?${query}`);
  }

  it('sends the browser to bsf-auth with PKCE, without any secret', async () => {
    const harness = await RouterTestingHarness.create();
    const params = await startLogin(harness, '/alternant/preuves');

    expect(leaveTo.mock.calls[0][0].startsWith(SETTINGS.authorizationUrl + '?')).toBe(true);
    expect(params.get('response_type')).toBe('code');
    expect(params.get('client_id')).toBe('passeport-dev');
    expect(params.get('redirect_uri')).toBe(`${window.location.origin}/callback`);
    expect(params.get('scope')).toBe('openid profile email');
    expect(params.get('code_challenge_method')).toBe('S256');
    expect(params.has('client_secret')).toBe(false);
    // /oauth2/authorize is never called in AJAX
    http.expectNone((request) => request.url.startsWith(SETTINGS.authorizationUrl));
  });

  it('exchanges the code, then opens the page asked for at first', async () => {
    const harness = await RouterTestingHarness.create();
    const params = await startLogin(harness, '/alternant/preuves');
    await comeBack(harness, `code=the-code&state=${params.get('state')}`);
    await answerSettings();

    const exchange = await vi.waitFor(() => http.expectOne(SETTINGS.tokenUrl));
    const body = new URLSearchParams(exchange.request.body.toString());
    expect(body.get('grant_type')).toBe('authorization_code');
    expect(body.get('code')).toBe('the-code');
    expect(await codeChallenge(body.get('code_verifier')!)).toBe(params.get('code_challenge'));
    exchange.flush({
      access_token: 'new-token',
      id_token: idToken({ given_name: 'Alice', family_name: 'Martin' }),
      expires_in: 1800,
    });

    const me = await vi.waitFor(() => http.expectOne('/api/v1/me'));
    expect(me.request.headers.get('Authorization')).toBe('Bearer new-token');
    me.flush({ id: 'user-1', email: 'a@exemple.test', roles: ['ALTERNANT'], space: 'APPRENTICE' });

    const router = TestBed.inject(Router);
    await vi.waitFor(() => expect(router.url).toBe('/alternant/preuves'));
    expect(TestBed.inject(Auth).accessToken()).toBe('new-token');
    expect(TestBed.inject(Auth).user()?.firstName).toBe('Alice');
    expect(TestBed.inject(SessionStore).session()).toMatchObject({
      idToken: idToken({ given_name: 'Alice', family_name: 'Martin' }),
      logoutUrl: SETTINGS.logoutUrl,
    });
  });

  it('does not leave the code in the address when the page asked for is forbidden', async () => {
    const harness = await RouterTestingHarness.create();
    const params = await startLogin(harness, '/validateur/historique');
    await comeBack(harness, `code=the-code&state=${params.get('state')}`);
    await answerSettings();
    (await vi.waitFor(() => http.expectOne(SETTINGS.tokenUrl))).flush({
      access_token: 'new-token',
      id_token: idToken({}),
      expires_in: 1800,
    });
    (await vi.waitFor(() => http.expectOne('/api/v1/me'))).flush({
      id: 'user-1',
      email: 'a@exemple.test',
      roles: ['ALTERNANT'],
      space: 'APPRENTICE',
    });

    const page = harness.fixture.nativeElement as HTMLElement;
    await vi.waitFor(() => expect(page.querySelector('h1')?.textContent).toBe('Accès refusé'));
    expect(TestBed.inject(Location).path()).toBe('/validateur/historique');
  });

  it('refuses a return with another state (forged)', async () => {
    const harness = await RouterTestingHarness.create();
    await startLogin(harness, '/alternant/preuves');
    await comeBack(harness, 'code=the-code&state=forged');

    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/connexion-impossible'));
    http.expectNone(SETTINGS.tokenUrl);
  });

  describe('during the session', () => {
    const now = () => Date.now();

    it('sends the token in the header, never in the address', () => {
      signIn('APPRENTICE', ['ALTERNANT']);
      TestBed.inject(HttpClient).get('/api/v1/proofs').subscribe();

      const call = http.expectOne('/api/v1/proofs');
      expect(call.request.headers.get('Authorization')).toBe('Bearer the-token');
      expect(call.request.urlWithParams).not.toContain('the-token');
    });

    it('never gives the token to another address', () => {
      signIn('APPRENTICE', ['ALTERNANT']);
      TestBed.inject(HttpClient).get('https://ailleurs.example/api/v1/proofs').subscribe();

      const call = http.expectOne('https://ailleurs.example/api/v1/proofs');
      expect(call.request.headers.has('Authorization')).toBe(false);
    });

    it('restarts the login once when several calls are refused (401)', async () => {
      signIn('APPRENTICE', ['ALTERNANT']);
      const answered = vi.fn();
      for (const url of ['/api/v1/goals', '/api/v1/proofs']) {
        TestBed.inject(HttpClient).get(url).subscribe({ next: answered, error: answered });
      }
      for (const url of ['/api/v1/goals', '/api/v1/proofs']) {
        http.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' });
      }
      await answerSettings();

      const url = await loginUrl(leaveTo);
      expect(url.toString()).not.toContain('the-token');
      expect(answered).not.toHaveBeenCalled();
      expect(TestBed.inject(Auth).isSignedIn()).toBe(false);
    });

    it('erases everything, then closes the shared session on bsf-auth', async () => {
      const harness = await RouterTestingHarness.create();
      signIn('APPRENTICE', ['ALTERNANT']);
      sessionStorage.setItem('passeport.draft.proof', '{}');
      await harness.navigateByUrl('/alternant/preuves');
      harness.fixture.nativeElement.querySelector('app-sidebar button').click();

      const url = await loginUrl(leaveTo);
      expect(url.origin + url.pathname).toBe(SETTINGS.logoutUrl);
      expect(Object.fromEntries(url.searchParams)).toEqual({
        id_token_hint: 'the-id-token',
        post_logout_redirect_uri: `${window.location.origin}/`,
      });
      expect(sessionStorage.length).toBe(0);
      expect(TestBed.inject(Auth).isSignedIn()).toBe(false);
      // By a navigation, never in AJAX: the session is in a cookie of bsf-auth
      http.verify();
    });

    it('does not even call the API with an expired token', async () => {
      signIn('APPRENTICE', ['ALTERNANT'], { expiresAt: now() - 1 });
      TestBed.inject(HttpClient).post('/api/v1/proofs', {}).subscribe();

      http.expectNone('/api/v1/proofs');
      await answerSettings();
      await loginUrl(leaveTo);
    });

    it('stops instead of looping when a brand new token is refused', async () => {
      signIn('APPRENTICE', ['ALTERNANT'], { obtainedAt: now() - 1000 });
      TestBed.inject(HttpClient).get('/api/v1/proofs').subscribe();
      http.expectOne('/api/v1/proofs').flush(null, { status: 401, statusText: 'Unauthorized' });

      await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/connexion-impossible'));
      expect(leaveTo).not.toHaveBeenCalled();
    });
  });
});
