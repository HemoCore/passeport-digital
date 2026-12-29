import { Routes } from '@angular/router';
import { Shell } from './layout/shell/shell';
import { AccessDenied } from './pages/access-denied/access-denied';
import { Callback } from './pages/callback/callback';
import { LoginFailed } from './pages/login-failed/login-failed';
import { accessDeniedGuard, homeGuard, spaceGuard } from './services/auth/auth-guards';

/**
 * Two spaces: apprentice (/alternant) and validator (/validateur), both inside the common layout (Shell).
 * - data.space: lets the layout pick the right menu.
 * - data.title: page title shown in the header (French, user-facing).
 *   Dashboards have none: the header greets the user instead.
 * Each space is reserved to its users (spaceGuard); the back-end checks the rights again on every call.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [homeGuard], children: [] },
  { path: 'callback', component: Callback },
  { path: 'acces-refuse', component: AccessDenied, canActivate: [accessDeniedGuard] },
  { path: 'connexion-impossible', component: LoginFailed },
  {
    path: '',
    component: Shell,
    children: [
      {
        path: 'alternant',
        data: { space: 'APPRENTICE' },
        canActivateChild: [spaceGuard('APPRENTICE')],
        children: [
          { path: '', pathMatch: 'full', redirectTo: 'tableau-de-bord' },
          {
            path: 'tableau-de-bord',
            loadComponent: () =>
              import('./pages/apprentice/dashboard/apprentice-dashboard').then((m) => m.ApprenticeDashboard),
          },
          {
            path: 'passeport',
            data: { title: 'Mon passeport' },
            loadComponent: () =>
              import('./pages/apprentice/passport/apprentice-passport').then((m) => m.ApprenticePassport),
          },
          {
            path: 'preuves',
            data: { title: 'Mes preuves' },
            loadComponent: () =>
              import('./pages/apprentice/proofs/apprentice-proofs').then((m) => m.ApprenticeProofs),
          },
          {
            path: 'parametres',
            data: { title: 'Paramètres' },
            loadComponent: () => import('./pages/settings/settings').then((m) => m.Settings),
          },
        ],
      },
      {
        path: 'validateur',
        data: { space: 'VALIDATOR' },
        canActivateChild: [spaceGuard('VALIDATOR')],
        children: [
          { path: '', pathMatch: 'full', redirectTo: 'tableau-de-bord' },
          {
            path: 'tableau-de-bord',
            loadComponent: () =>
              import('./pages/validator/dashboard/validator-dashboard').then((m) => m.ValidatorDashboard),
          },
          {
            path: 'preuves-a-valider',
            data: { title: 'Preuves à valider' },
            loadComponent: () =>
              import('./pages/validator/proofs-to-validate/proofs-to-validate').then((m) => m.ProofsToValidate),
          },
          {
            path: 'alternants',
            data: { title: 'Mes alternants' },
            loadComponent: () =>
              import('./pages/validator/apprentices/validator-apprentices').then((m) => m.ValidatorApprentices),
          },
          {
            path: 'historique',
            data: { title: 'Historique des validations' },
            loadComponent: () =>
              import('./pages/validator/history/validation-history').then((m) => m.ValidationHistory),
          },
          {
            path: 'parametres',
            data: { title: 'Paramètres' },
            loadComponent: () => import('./pages/settings/settings').then((m) => m.Settings),
          },
        ],
      },
    ],
  },
  { path: '**', redirectTo: '' },
];