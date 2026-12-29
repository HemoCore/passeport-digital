/** The two spaces of the Passeport; the back-end deduces the user's one from the token's roles. */
export type Space = 'APPRENTICE' | 'VALIDATOR';

/** `GET /api/v1/auth/config`: where to sign in and out (bsf-auth, or the test token generator). */
export interface LoginSettings {
  authorizationUrl: string;
  tokenUrl: string;
  logoutUrl: string;
  clientId: string;
  scope: string;
}

/** Answer of the token endpoint (bsf-auth contract, `TokenResponse`). */
export interface TokenResponse {
  access_token: string;
  id_token: string;
  /** Lifetime of the access token, in seconds. */
  expires_in: number;
}

/** `GET /api/v1/me`: `space` is null when no role gives access to the Passeport. */
export interface Me {
  id: string;
  email: string | null;
  roles: string[];
  space: Space | null;
}

/** The signed-in user: rights come from `Me`, names from the id_token (display only). */
export interface User extends Me {
  firstName: string;
  lastName: string;
}
