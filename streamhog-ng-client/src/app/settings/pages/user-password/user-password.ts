import { Component, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AccountService } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../error-message';
import { MIN_PASSWORD_LENGTH, passwordError } from '../../password-validation';

@Component({
    selector: 'streamhog-user-password',
    imports: [Loading],
    templateUrl: './user-password.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', './user-password.scss'],
})
export class UserPassword {
    private accountService = inject(AccountService);
    private toastService = inject(ToastService);

    readonly minPasswordLength = MIN_PASSWORD_LENGTH;

    currentPassword = signal('');
    newPassword = signal('');
    confirmPassword = signal('');
    submitting = signal(false);

    passwordError = computed(() => {
        if (this.newPassword() && this.newPassword() === this.currentPassword()) {
            return 'The new password must differ from the current one';
        }
        return passwordError(this.newPassword(), this.confirmPassword());
    });

    valid = computed(() => this.currentPassword().length > 0 && !this.passwordError());

    submit() {
        this.submitting.set(true);
        this.accountService.changePassword({
            currentPassword: this.currentPassword(),
            newPassword: this.newPassword(),
        }).subscribe({
            next: () => {
                this.submitting.set(false);
                this.currentPassword.set('');
                this.newPassword.set('');
                this.confirmPassword.set('');
                this.toastService.success('Password changed, other devices were signed out');
            },
            error: (error: HttpErrorResponse) => {
                this.submitting.set(false);
                this.toastService.error(errorMessage(error, 'Failed changing password'));
            },
        });
    }
}
