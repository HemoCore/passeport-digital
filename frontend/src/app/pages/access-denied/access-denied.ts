import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Auth } from '../../services/auth/auth';
import { HOME_OF } from '../../services/auth/auth-guards';

@Component({
  selector: 'app-access-denied',
  imports: [RouterLink],
  templateUrl: './access-denied.html',
})
export class AccessDenied {
  protected readonly auth = inject(Auth);

  /** Null for a user without any role in the Passeport: there is no page to go back to. */
  protected readonly home = computed(() => {
    const space = this.auth.user()?.space;
    return space ? HOME_OF[space] : null;
  });
}
