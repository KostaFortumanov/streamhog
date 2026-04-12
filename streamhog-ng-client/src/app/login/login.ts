import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthProvider } from '../service/auth-provider';
import { map, mergeMap } from 'rxjs';
import { LucideLogIn } from '@lucide/angular';
import { ToastService } from '../layout/toasts/toast.service';

@Component({
    selector: 'streamhog-login',
    imports: [
        NgOptimizedImage,
        ReactiveFormsModule,
        LucideLogIn,
    ],
    templateUrl: './login.html',
    styleUrl: './login.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Login {
    private authProvider = inject(AuthProvider);
    private router = inject(Router);
    private route = inject(ActivatedRoute);
    private toastService = inject(ToastService);

    loginForm = new FormGroup({
        username: new FormControl<string>('', { nonNullable: true }),
        password: new FormControl<string>('', { nonNullable: true }),
    });

    login() {
        this.authProvider.login(this.loginForm.getRawValue()).pipe(
            mergeMap(() => this.route.queryParams),
            map((params) => params['returnUrl']),
        ).subscribe({
            next: returnUrl => {
                void this.router.navigateByUrl(returnUrl || '/');
            },
            error: () => {
                this.toastService.error('Incorrect username or password');
            },
        });
    }
}
