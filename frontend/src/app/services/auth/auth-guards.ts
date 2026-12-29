import { inject } from '@angular/core';
import { CanActivateChildFn, CanActivateFn, RedirectCommand, Router } from '@angular/router';
import { Space } from '../../models/auth';
import { Auth } from './auth';

export const HOME_OF: Record<Space, string> = {
  APPRENTICE: '/alternant/tableau-de-bord',
  VALIDATOR: '/validateur/tableau-de-bord',
};

/** Shows "Accès refusé" under the requested address, also when coming back from the login page. */
function accessDenied(router: Router, requestedUrl: string): RedirectCommand {
  return new RedirectCommand(router.parseUrl('/acces-refuse'), { browserUrl: requestedUrl });
}

/** Opens a space only to its users. Runs at each change of page, so an expired token is noticed too. */
export function spaceGuard(space: Space): CanActivateChildFn {
  return async (_route, state) => {
    const auth = inject(Auth);
    const router = inject(Router);
    if (!auth.isSignedIn()) {
      await auth.login(state.url);
      return false;
    }
    return auth.user()?.space === space || accessDenied(router, state.url);
  };
}

/** "Accès refusé" is about a signed-in user. */
export const accessDeniedGuard: CanActivateFn = async () => {
  const auth = inject(Auth);
  if (!auth.isSignedIn()) {
    // The browser history restores this page on `/` after a logout: without this, no way to sign in again
    await auth.login('/');
    return false;
  }
  return true;
};

/** `/`: opens the user's own space. */
export const homeGuard: CanActivateFn = async () => {
  const auth = inject(Auth);
  const router = inject(Router);
  if (!auth.isSignedIn()) {
    await auth.login('/');
    return false;
  }
  const space = auth.user()?.space;
  return space ? router.parseUrl(HOME_OF[space]) : accessDenied(router, '/');
};
