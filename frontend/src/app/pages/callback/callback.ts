import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Auth } from '../../services/auth/auth';

/** Return address declared at bsf-auth: only passes through. */
@Component({
  selector: 'app-callback',
  template: `<p class="standalone-page" role="status">Connexion en cours…</p>`,
})
export class Callback implements OnInit {
  private readonly auth = inject(Auth);
  private readonly route = inject(ActivatedRoute);

  ngOnInit(): void {
    const query = this.route.snapshot.queryParamMap;
    void this.auth.completeLogin({ code: query.get('code'), state: query.get('state') });
  }
}
