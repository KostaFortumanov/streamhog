import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthProvider } from '../service/auth-provider';
import { catchError, map, of } from 'rxjs';

export const notAuthenticatedGuard: CanActivateFn = (route, state) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);

    return authProvider.getAuthentication().pipe(
        map(auth => {
            if (auth) {
                const redirectTo = route.queryParams['returnUrl'];
                return router.parseUrl(redirectTo ? redirectTo : '/');
            } else {
                return true;
            }
        }),
        catchError(() => of(router.createUrlTree(['/unavailable'], { queryParams: { returnUrl: state.url } }))),
    );
};
