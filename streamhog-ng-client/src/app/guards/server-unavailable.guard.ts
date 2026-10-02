import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthProvider } from '../service/auth-provider';
import { catchError, map, of } from 'rxjs';

export const serverUnavailableGuard: CanActivateFn = (route, _1) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);

    return authProvider.getAuthentication().pipe(
        map(() => {
            const redirectTo = route.queryParams['returnUrl'];
            return router.parseUrl(redirectTo ? redirectTo : '/');
        }),
        catchError(() => of(true)),
    );
};
