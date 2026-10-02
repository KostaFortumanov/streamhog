import { Component, inject, signal } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize } from 'rxjs';
import { LucideRefreshCw, LucideServerOff } from '@lucide/angular';
import { AuthProvider } from '../service/auth-provider';
import { ToastService } from '../layout/toasts/toast.service';

@Component({
    selector: 'streamhog-unavailable',
    imports: [
        NgOptimizedImage,
        LucideRefreshCw,
        LucideServerOff,
    ],
    templateUrl: './unavailable.html',
    styleUrl: './unavailable.scss',
})
export class Unavailable {
    private authProvider = inject(AuthProvider);
    private router = inject(Router);
    private route = inject(ActivatedRoute);
    private toastService = inject(ToastService);

    readonly retrying = signal(false);

    retry() {
        this.retrying.set(true);
        this.authProvider.getAuthentication(true).pipe(
            finalize(() => this.retrying.set(false)),
        ).subscribe({
            next: () => {
                void this.router.navigateByUrl(this.route.snapshot.queryParams['returnUrl'] || '/');
            },
            error: () => {
                this.toastService.error('Server is still unavailable');
            },
        });
    }
}
