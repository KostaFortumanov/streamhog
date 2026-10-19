import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthProvider } from './auth-provider';

const AUTH_URLS = ['/api/login', '/api/authenticated', '/api/logout'];
const PUBLIC_ROUTES = ['/login', '/setup', '/unavailable'];

export const unauthorizedInterceptor: HttpInterceptorFn = (request, next) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);

    return next(request).pipe(
        catchError(error => {
            if (error instanceof HttpErrorResponse && error.status === 401 && !AUTH_URLS.includes(request.url)) {
                const currentUrl = router.url;
                authProvider.clearAuthentication();
                if (!PUBLIC_ROUTES.some(route => currentUrl.startsWith(route))) {
                    void router.navigate(['/login'], { queryParams: { returnUrl: currentUrl == '/' ? null : currentUrl } });
                }
            }
            return throwError(() => error);
        }),
    );
};
