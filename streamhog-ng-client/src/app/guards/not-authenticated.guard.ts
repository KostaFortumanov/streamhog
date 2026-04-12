import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthProvider } from '../service/auth-provider';
import { map } from 'rxjs';

export const notAuthenticatedGuard: CanActivateFn = (_, _1) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);

    return authProvider.getAuthentication().pipe(
        map(auth => {
            if (auth) {
                return router.parseUrl('/');
            } else {
                return true;
            }
        }),
    );
};
