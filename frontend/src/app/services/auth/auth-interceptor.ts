import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { NEVER, catchError, throwError } from 'rxjs';
import { Auth } from './auth';

// Only our own API receives the token, never another address
const API = '/api/v1/';
const PUBLIC_ROUTES = ['/api/v1/auth/config', '/api/v1/status'];

/** Adds the token to the API calls, and restarts the login when it has expired or is refused (401). */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(Auth);
  const router = inject(Router);

  if (
    !request.url.startsWith(API) ||
    PUBLIC_ROUTES.includes(request.url) ||
    request.headers.has('Authorization')
  ) {
    return next(request);
  }

  const token = auth.accessToken();
  if (!token) {
    void auth.login(router.url);
    // No answer: the browser is leaving the page
    return NEVER;
  }

  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        void auth.tokenRefused(router.url);
        return NEVER;
      }
      return throwError(() => error);
    }),
  );
};
