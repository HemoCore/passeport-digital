import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { routes } from '../app.routes';
import { Me, Space } from '../models/auth';
import { LEAVE_TO } from '../services/auth/auth';
import { authInterceptor } from '../services/auth/auth-interceptor';
import { Session, SessionStore } from '../services/auth/session-store';

export const SETTINGS = {
  authorizationUrl: 'http://localhost:9000/oauth2/authorize',
  tokenUrl: 'http://localhost:9000/oauth2/token',
  logoutUrl: 'http://localhost:9000/connect/logout',
  clientId: 'passeport-dev',
  scope: 'openid profile email',
};

/** The real application (routes, guards, interceptor); only the network and the browser exit are fake. */
export function setUpApp(): { leaveTo: ReturnType<typeof vi.fn<(url: string) => void>> } {
  sessionStorage.clear();
  const leaveTo = vi.fn<(url: string) => void>();
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes),
      provideHttpClient(withInterceptors([authInterceptor])),
      provideHttpClientTesting(),
      { provide: LEAVE_TO, useValue: leaveTo },
    ],
  });
  return { leaveTo };
}

export function signIn(
  space: Space | null,
  roles: string[],
  overrides: Partial<Session> = {},
  id = 'user-1',
): void {
  const now = Date.now();
  const me: Me = { id, email: 'alice.martin@exemple.test', roles, space };
  TestBed.inject(SessionStore).save({
    accessToken: 'the-token',
    idToken: 'the-id-token',
    logoutUrl: SETTINGS.logoutUrl,
    obtainedAt: now - 60_000,
    expiresAt: now + 600_000,
    user: { ...me, firstName: 'Alice', lastName: 'Martin' },
    ...overrides,
  });
}

/** Answers the settings request that starts every login. */
export async function answerSettings(): Promise<void> {
  const http = TestBed.inject(HttpTestingController);
  await vi.waitFor(() => http.expectOne('/api/v1/auth/config').flush(SETTINGS));
}

/** Address of the login page the browser was sent to. */
export async function loginUrl(leaveTo: ReturnType<typeof vi.fn<(url: string) => void>>): Promise<URL> {
  await vi.waitFor(() => expect(leaveTo).toHaveBeenCalledOnce());
  return new URL(leaveTo.mock.calls[0][0]);
}

/** An unsigned token: enough for the front-end, which only displays the names. */
export function idToken(claims: object): string {
  const bytes = new TextEncoder().encode(JSON.stringify(claims));
  const payload = btoa(String.fromCharCode(...bytes)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `header.${payload}.signature`;
}
