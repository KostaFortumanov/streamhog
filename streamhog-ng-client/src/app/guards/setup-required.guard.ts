import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { catchError, map, of, switchMap } from 'rxjs';
import { AuthProvider } from '../service/auth-provider';
import { SetupProvider } from '../service/setup-provider';

export const setupRequiredGuard: CanActivateFn = (_, state) => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);
    const setupProvider = inject(SetupProvider);
    const setup = router.createUrlTree(['/setup']);

    return setupProvider.getStatus().pipe(
        switchMap(status => {
            switch (status) {
                case 'ADMIN_REQUIRED':
                    return of(setup);
                case 'IN_PROGRESS':
                    return authProvider.getAuthentication().pipe(map(auth => auth?.role === 'ADMIN' ? setup : true));
                default:
                    return of(true);
            }
        }),
        catchError(() => of(router.createUrlTree(['/unavailable'], { queryParams: { returnUrl: state.url == '/' ? null : state.url } }))),
    );
};
