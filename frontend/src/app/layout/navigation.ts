import { Space, User } from '../models/auth';

export interface NavItem {
  label: string;
  link: string;
  /** SVG paths drawn in a 24 x 24 box. */
  iconPaths: string[];
}

export interface CurrentUser {
  firstName: string;
  lastName: string;
  initials: string;
  role: string;
}

const ICONS = {
  dashboard: ['M4 13h6V4H4v9Zm10 7h6V11h-6v9ZM4 20h6v-3H4v3Zm10-13h6V4h-6v3Z'],
  passport: [
    'm12 3 2.3 2.1 3.1-.1.4 3.1 2.2 2.2-1.7 2.6.5 3-3 1.1-1.5 2.7-2.8-1.3-2.8 1.3L7.2 17l-3-1.1.5-3L3 10.3l2.2-2.2L5.6 5l3.1.1L11 3h1Z',
    'm8.7 11.5 2 2 4.5-5',
  ],
  proofs: ['M6 3.5h8l4 4v13H6v-17Z', 'M14 3.5v4h4M9 12h6M9 16h4'],
  proofsToValidate: ['M6 3.5h9l3 3v14H6v-17Z', 'm9 13 2 2 4-5M15 3.5v3h3'],
  apprentices: [
    'M16 20v-2a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v2M9.5 10a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7ZM17 10l2 2 3-4',
  ],
  history: ['M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3 2'],
  settings: [
    'M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z',
    'M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-2.8 2.8-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.6v.2h-4V21a1.7 1.7 0 0 0-1-1.6 1.7 1.7 0 0 0-1.9.3l-.1.1L4.2 17l.1-.1a1.7 1.7 0 0 0 .3-1.9A1.7 1.7 0 0 0 3 14H2.8v-4H3a1.7 1.7 0 0 0 1.6-1 1.7 1.7 0 0 0-.3-1.9L4.2 7 7 4.2l.1.1A1.7 1.7 0 0 0 9 4.6 1.7 1.7 0 0 0 10 3V2.8h4V3a1.7 1.7 0 0 0 1 1.6 1.7 1.7 0 0 0 1.9-.3l.1-.1L19.8 7l-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.6 1h.2v4H21a1.7 1.7 0 0 0-1.6 1Z',
  ],
};

/** Menu of each space (labels are user-facing, in French). */
export const NAVIGATION: Record<Space, { sectionLabel: string; items: NavItem[]; settings: NavItem }> = {
  APPRENTICE: {
    sectionLabel: 'Mon espace',
    items: [
      { label: 'Tableau de bord', link: '/alternant/tableau-de-bord', iconPaths: ICONS.dashboard },
      { label: 'Mon passeport', link: '/alternant/passeport', iconPaths: ICONS.passport },
      { label: 'Mes preuves', link: '/alternant/preuves', iconPaths: ICONS.proofs },
    ],
    settings: { label: 'Paramètres', link: '/alternant/parametres', iconPaths: ICONS.settings },
  },
  VALIDATOR: {
    sectionLabel: 'Espace validateur',
    items: [
      { label: 'Tableau de bord', link: '/validateur/tableau-de-bord', iconPaths: ICONS.dashboard },
      { label: 'Preuves à valider', link: '/validateur/preuves-a-valider', iconPaths: ICONS.proofsToValidate },
      { label: 'Mes alternants', link: '/validateur/alternants', iconPaths: ICONS.apprentices },
      { label: 'Historique des validations', link: '/validateur/historique', iconPaths: ICONS.history },
    ],
    settings: { label: 'Paramètres', link: '/validateur/parametres', iconPaths: ICONS.settings },
  },
};

/** User-facing name of the roles that open the Passeport. */
const ROLE_LABELS: Record<string, string> = {
  ALTERNANT: 'Alternant',
  TUTEUR: 'Tuteur entreprise',
  REFERENT_M2I: 'Référent M2i',
  REFERENT_MAALSI: 'Référent MAALSI',
  RESPONSABLE_PEDAGOGIQUE: 'Responsable pédagogique',
};

/** What the layout shows of the signed-in user. */
export function toCurrentUser(user: User): CurrentUser {
  const { firstName, lastName } = user;
  return {
    firstName,
    lastName,
    initials: (firstName.charAt(0) + lastName.charAt(0)).toUpperCase(),
    role: user.roles.flatMap((role) => ROLE_LABELS[role] ?? []).join(' · '),
  };
}
