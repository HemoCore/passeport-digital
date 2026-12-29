import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, InjectionToken, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { LoginSettings, Me, TokenResponse, User } from '../../models/auth';
import { DraftStore } from './draft-store';
import { codeChallenge, randomToken, readClaims } from './pkce';
import { SessionStore } from './session-store';

/** Leaves the application for another page. */
export const LEAVE_TO = new InjectionToken<(url: string) => void>('LEAVE_TO', {
  providedIn: 'root',
  // replace: "Back" from the login page must not return to an empty screen
  factory: () => (url) => window.location.replace(url),
});

interface PendingLogin {
  state: string;
  verifier: string;
  returnUrl: string;
}

const PENDING_KEY = 'passeport.login';
// A token refused this soon after the login will be refused again: stop instead of looping
const FRESH_TOKEN_MS = 30_000;

/** Common OIDC login of the Portail (bsf-auth): authorization code with PKCE, public client. */
@Injectable({ providedIn: 'root' })
export class Auth {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly sessions = inject(SessionStore);
  private readonly drafts = inject(DraftStore);
  private readonly leaveTo = inject(LEAVE_TO);
  private leaving = false;

  readonly user = computed<User | null>(() => this.sessions.session()?.user ?? null);

  isSignedIn(): boolean {
    return this.sessions.isValid();
  }

  /** To send in the `Authorization` header, never in a URL. Null when it is missing or expired. */
  accessToken(): string | null {
    return this.sessions.isValid() ? this.sessions.session()!.accessToken : null;
  }

  /** Sends the browser to the login page, then back to `returnUrl`. */
  async login(returnUrl: string): Promise<void> {
    if (this.leaving) {
      return;
    }
    this.leaving = true;
    this.drafts.saveAll();
    this.sessions.forgetToken();
    try {
      const settings = await this.settings();
      const pending: PendingLogin = { state: randomToken(), verifier: randomToken(), returnUrl };
      const params = new URLSearchParams({
        response_type: 'code',
        client_id: settings.clientId,
        redirect_uri: this.redirectUri(),
        scope: settings.scope,
        state: pending.state,
        code_challenge: await codeChallenge(pending.verifier),
        code_challenge_method: 'S256',
      });
      sessionStorage.setItem(PENDING_KEY, JSON.stringify(pending));
      this.leaveTo(`${settings.authorizationUrl}?${params}`);
    } catch (error) {
      console.error('Login could not start', error);
      this.leaving = false;
      this.showFailure();
    }
  }

  async tokenRefused(returnUrl: string): Promise<void> {
    const session = this.sessions.session();
    if (!this.leaving && session && Date.now() - session.obtainedAt < FRESH_TOKEN_MS) {
      this.drafts.saveAll();
      this.sessions.forgetToken();
      this.showFailure();
      return;
    }
    await this.login(returnUrl);
  }

  /** On `/callback`: exchanges the code for the tokens, then opens the page asked for at first. */
  async completeLogin(callback: { code: string | null; state: string | null }): Promise<void> {
    const pending = this.takePendingLogin();
    if (!pending && this.isSignedIn()) {
      // "Back" to an old /callback address: the user is already signed in
      await this.router.navigateByUrl('/', { replaceUrl: true });
      return;
    }
    if (!pending || !callback.code || callback.state !== pending.state) {
      this.showFailure();
      return;
    }
    try {
      const settings = await this.settings();
      const body = new HttpParams({
        fromObject: {
          grant_type: 'authorization_code',
          code: callback.code,
          redirect_uri: this.redirectUri(),
          client_id: settings.clientId,
          code_verifier: pending.verifier,
        },
      });
      const obtainedAt = Date.now();
      const tokens = await firstValueFrom(this.http.post<TokenResponse>(settings.tokenUrl, body));
      const me = await firstValueFrom(
        this.http.get<Me>('/api/v1/me', {
          headers: new HttpHeaders({ Authorization: `Bearer ${tokens.access_token}` }),
        }),
      );
      this.sessions.save({
        accessToken: tokens.access_token,
        idToken: tokens.id_token,
        logoutUrl: settings.logoutUrl,
        obtainedAt,
        expiresAt: obtainedAt + tokens.expires_in * 1000,
        user: { ...me, ...namesFrom(tokens.id_token, me) },
      });
      await this.router.navigateByUrl(pending.returnUrl, { replaceUrl: true });
    } catch (error) {
      console.error('Login could not be completed', error);
      this.showFailure();
    }
  }

  /** Closes the session shared by the Portail and the Passeport, then comes back to the login page. */
  logout(): void {
    const session = this.sessions.session();
    if (this.leaving || !session) {
      return;
    }
    this.leaving = true;
    // Tokens and drafts: nothing of this user stays in the tab
    sessionStorage.clear();
    this.sessions.forgetToken();
    const params = new URLSearchParams({
      id_token_hint: session.idToken,
      // Declared as is on the bsf-auth side, final slash included
      post_logout_redirect_uri: `${window.location.origin}/`,
    });
    this.leaveTo(`${session.logoutUrl}?${params}`);
  }

  private settings(): Promise<LoginSettings> {
    return firstValueFrom(this.http.get<LoginSettings>('/api/v1/auth/config'));
  }

  // Declared as is on the bsf-auth side, for each environment
  private redirectUri(): string {
    return `${window.location.origin}/callback`;
  }

  private takePendingLogin(): PendingLogin | null {
    const stored = sessionStorage.getItem(PENDING_KEY);
    sessionStorage.removeItem(PENDING_KEY);
    return stored ? (JSON.parse(stored) as PendingLogin) : null;
  }

  private showFailure(): void {
    void this.router.navigateByUrl('/connexion-impossible', { replaceUrl: true });
  }
}

function namesFrom(idToken: string, me: Me): Pick<User, 'firstName' | 'lastName'> {
  const claims = readClaims(idToken);
  const text = (value: unknown) => (typeof value === 'string' ? value : '');
  const firstName = text(claims['given_name']);
  const lastName = text(claims['family_name']);
  // Without the names, the beginning of the e-mail address is better than an empty greeting
  return firstName || lastName
    ? { firstName, lastName }
    : { firstName: me.email?.split('@')[0] ?? '', lastName: '' };
}
