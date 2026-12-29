import { Injectable, signal } from '@angular/core';
import { User } from '../../models/auth';

export interface Session {
  accessToken: string;
  /** Only to sign out: bsf-auth asks for it to close the session. */
  idToken: string;
  logoutUrl: string;
  obtainedAt: number;
  expiresAt: number;
  user: User;
}

// Renewed slightly before the end, so that a token never expires on its way to the API
const EXPIRY_MARGIN_MS = 10_000;
const STORAGE_KEY = 'passeport.session';

/** The tokens and their user, in this tab only: they survive a reload and disappear when it is closed. */
@Injectable({ providedIn: 'root' })
export class SessionStore {
  private readonly current = signal<Session | null>(SessionStore.read());

  readonly session = this.current.asReadonly();

  isValid(): boolean {
    const session = this.current();
    return session !== null && Date.now() < session.expiresAt - EXPIRY_MARGIN_MS;
  }

  save(session: Session): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.current.set(session);
  }

  /** Forgets the tokens. The screen keeps showing the user until the browser leaves the page. */
  forgetToken(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.current.update((session) => session && { ...session, accessToken: '', idToken: '', expiresAt: 0 });
  }

  private static read(): Session | null {
    try {
      return JSON.parse(sessionStorage.getItem(STORAGE_KEY) ?? 'null');
    } catch {
      return null;
    }
  }
}
