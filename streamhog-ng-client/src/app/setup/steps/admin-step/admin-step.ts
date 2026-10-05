import { Component, computed, inject, output, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { LucideArrowRight } from '@lucide/angular';
import { SetupProvider } from '../../../service/setup-provider';
import { ToastService } from '../../../layout/toasts/toast.service';
import { Loading } from '../../../shared/loading/loading';
import { errorMessage } from '../../../settings/error-message';
import { MIN_PASSWORD_LENGTH, passwordError } from '../../../settings/password-validation';

@Component({
    selector: 'streamhog-admin-step',
    imports: [Loading, LucideArrowRight],
    templateUrl: './admin-step.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', '../step.scss'],
})
export class AdminStep {
    private setupProvider = inject(SetupProvider);
    private toastService = inject(ToastService);

    done = output<void>();

    readonly minPasswordLength = MIN_PASSWORD_LENGTH;

    username = signal('');
    password = signal('');
    confirmPassword = signal('');
    submitting = signal(false);

    passwordError = computed(() => passwordError(this.password(), this.confirmPassword()));
    valid = computed(() => this.username().trim().length > 0 && !this.passwordError());

    submit() {
        this.submitting.set(true);
        this.setupProvider.createAdmin({ username: this.username(), password: this.password() }).subscribe({
            next: () => this.done.emit(),
            error: (error: HttpErrorResponse) => {
                this.submitting.set(false);
                this.toastService.error(errorMessage(error, 'Failed creating admin account'));
            },
        });
    }
}
