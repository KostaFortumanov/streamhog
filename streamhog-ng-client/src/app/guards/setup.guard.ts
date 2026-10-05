import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { catchError, map, of, switchMap } from 'rxjs';
import { AuthProvider } from '../service/auth-provider';
import { SetupProvider } from '../service/setup-provider';

export const setupGuard: CanActivateFn = (_, state) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);
    const setupProvider = inject(SetupProvider);

    return setupProvider.getStatus().pipe(
        switchMap(status => {
            switch (status) {
                case 'ADMIN_REQUIRED':
                    return of(true);
                case 'IN_PROGRESS':
                    return authProvider.getAuthentication().pipe(map(auth => {
                        if (auth?.role === 'ADMIN') {
                            return true;
                        }
                        return auth
                            ? router.createUrlTree(['/'])
                            : router.createUrlTree(['/login'], { queryParams: { returnUrl: '/setup' } });
                    }));
                default:
                    return of(router.createUrlTree(['/']));
            }
        }),
        catchError(() => of(router.createUrlTree(['/unavailable'], { queryParams: { returnUrl: state.url } }))),
    );
};
