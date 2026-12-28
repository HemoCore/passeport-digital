import { idToken } from '../../testing/auth-testing';
import { codeChallenge, readClaims } from './pkce';

describe('PKCE', () => {
  it('computes the challenge of the RFC 7636 example', async () => {
    expect(await codeChallenge('dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk')).toBe(
      'E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM',
    );
  });

  it('reads accented names, and nothing from a broken token', () => {
    expect(readClaims(idToken({ given_name: 'Zoé' }))['given_name']).toBe('Zoé');
    expect(readClaims('not-a-token')).toEqual({});
  });
});
