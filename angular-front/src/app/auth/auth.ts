import { Service, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_CONFIG } from '../config';

export type Role = 'CLIENT' | 'CONSEILLER';

@Service()
export class AuthService {
  private keycloak = new Keycloak(KEYCLOAK_CONFIG);

  readonly displayName = signal('');
  readonly roles = signal<Role[]>([]);

  // redirects to the Keycloak login page when there is no session
  async init() {
    await this.keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
    const token = this.keycloak.tokenParsed;
    this.displayName.set(token?.['given_name'] ?? token?.['preferred_username'] ?? '');
    this.roles.set((token?.realm_access?.roles ?? []).filter(r => r === 'CLIENT' || r === 'CONSEILLER'));
  }

  hasRole(role: Role): boolean {
    return this.roles().includes(role);
  }

  // refreshes the token when it expires in less than 30 seconds
  async getToken(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch (err) {
      // keycloak-js clears the token when the session is over, but keeps it on a network error
      if (!this.keycloak.token) {
        await this.keycloak.login();
      }
      throw err;
    }
    return this.keycloak.token;
  }

  logout() {
    return this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }
}
