import { Component, inject } from '@angular/core';
import { Auth } from '../../services/auth/auth';

@Component({
  selector: 'app-login-failed',
  templateUrl: './login-failed.html',
})
export class LoginFailed {
  private readonly auth = inject(Auth);

  protected retry(): void {
    void this.auth.login('/');
  }
}
