import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthProvider } from '../service/auth-provider';
import { map } from 'rxjs';

export const notAuthenticatedGuard: CanActivateFn = (route, _1) => {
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
    );
};
