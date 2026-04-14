import { inject, Injectable } from '@angular/core';
import { AuthenticationResponse, AuthService, LoginRequest } from '../../api';
import { catchError, Observable, of, shareReplay, switchMap } from 'rxjs';

@Injectable({
    providedIn: 'root',
})
export class AuthProvider {
    private authService = inject(AuthService);

    private authentication$: Observable<AuthenticationResponse | null> = of(null);
    private checked = false;

    getAuthentication(forceReload: boolean = false): Observable<AuthenticationResponse | null> {
        if (forceReload) {
            this.checked = false;
        }

        if (!this.checked) {
            this.checked = true;
            this.authentication$ = this.authService.authenticated().pipe(
                catchError(error => {
                    console.error(error);
                    return of(null);
                }),
                shareReplay(1),
            );
        }

        return this.authentication$;
    }

    login(loginRequest: LoginRequest): Observable<AuthenticationResponse | null> {
        return this.authService.login(loginRequest).pipe(
            switchMap(() => this.getAuthentication(true)),
        );
    }
}
