import { computed, inject, Injectable, signal } from '@angular/core';
import { AuthenticationResponse, AuthService, LoginRequest, UserPermission } from '../../api';
import { catchError, Observable, of, shareReplay, switchMap, tap, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

@Injectable({
    providedIn: 'root',
})
export class AuthProvider {
    private authService = inject(AuthService);

    private authentication$: Observable<AuthenticationResponse | null> = of(null);
    private checked = false;

    private readonly authentication = signal<AuthenticationResponse | null>(null);

    readonly username = computed(() => this.authentication()?.username);
    readonly isAdmin = computed(() => this.authentication()?.role === 'ADMIN');

    hasPermission(permission: UserPermission): boolean {
        return this.authentication()?.permissions.includes(permission) ?? false;
    }

    getAuthentication(forceReload: boolean = false): Observable<AuthenticationResponse | null> {
        if (forceReload) {
            this.checked = false;
        }

        if (!this.checked) {
            this.checked = true;
            this.authentication$ = this.authService.authenticated().pipe(
                catchError(error => {
                    if (error instanceof HttpErrorResponse && (error.status === 401 || error.status === 403)) {
                        return of(null);
                    }
                    this.checked = false;
                    return throwError(() => error);
                }),
                tap(authentication => this.authentication.set(authentication)),
                shareReplay(1),
            );
        }

        return this.authentication$;
    }

    logout(): Observable<unknown> {
        return this.authService.logout().pipe(
            tap(() => this.clearAuthentication()),
        );
    }

    clearAuthentication() {
        this.authentication.set(null);
        this.authentication$ = of(null);
        this.checked = true;
    }

    login(loginRequest: LoginRequest): Observable<AuthenticationResponse | null> {
        return this.authService.login(loginRequest).pipe(
            switchMap(() => this.getAuthentication(true)),
        );
    }
}
