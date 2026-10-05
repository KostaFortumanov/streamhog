import { inject, Injectable } from '@angular/core';
import { map, Observable, shareReplay, switchMap, tap } from 'rxjs';
import { SetupAdminRequest, SetupService, SetupStatusResponse } from '../../api';
import { AuthProvider } from './auth-provider';

export type SetupStatus = SetupStatusResponse['status'];

@Injectable({
    providedIn: 'root',
})
export class SetupProvider {
    private setupService = inject(SetupService);
    private authProvider = inject(AuthProvider);

    private status$?: Observable<SetupStatus>;

    getStatus(forceReload: boolean = false): Observable<SetupStatus> {
        if (forceReload || !this.status$) {
            this.status$ = this.setupService.setupStatus().pipe(
                map(response => response.status),
                tap({ error: () => this.status$ = undefined }),
                shareReplay(1),
            );
        }
        return this.status$;
    }

    createAdmin(request: SetupAdminRequest): Observable<SetupStatus> {
        return this.setupService.createAdmin(request).pipe(
            switchMap(() => this.authProvider.getAuthentication(true)),
            switchMap(() => this.getStatus(true)),
        );
    }

    complete(): Observable<SetupStatus> {
        return this.setupService.completeSetup().pipe(
            switchMap(() => this.getStatus(true)),
        );
    }
}
