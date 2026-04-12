import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthProvider } from '../service/auth-provider';
import { map } from 'rxjs';

export const basicAuthGuard: CanActivateFn = (_, state) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);

    return authProvider.getAuthentication().pipe(
        map(auth => {
            if (auth) {
                return true;
            } else {
                return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url == '/' ? null : state.url } });
            }
        }),
    );
};
