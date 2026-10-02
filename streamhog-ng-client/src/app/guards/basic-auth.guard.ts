import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthProvider } from '../service/auth-provider';
import { catchError, map, of } from 'rxjs';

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
        catchError(() => of(router.createUrlTree(['/unavailable'], { queryParams: { returnUrl: state.url == '/' ? null : state.url } }))),
    );
};
