import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { map } from 'rxjs';
import { AuthProvider } from '../service/auth-provider';

export const adminGuard: CanActivateFn = () => {
    const router = inject(Router);
    const authProvider = inject(AuthProvider);

    return authProvider.getAuthentication().pipe(
        map(auth => auth?.role === 'ADMIN' ? true : router.createUrlTree(['/'])),
    );
};
