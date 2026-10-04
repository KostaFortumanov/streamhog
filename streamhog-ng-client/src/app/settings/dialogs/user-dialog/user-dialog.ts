import { Component, computed, inject, input, OnInit, output, signal, viewChild } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AdminUsersService, UserResponse } from '../../../../api';
import { Modal } from '../../../shared/modal/modal';
import { ModalComponent } from '../../../shared/modal/modal.service';
import { Loading } from '../../../shared/loading/loading';
import { Select } from '../../../shared/select/select';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../error-message';
import { MIN_PASSWORD_LENGTH, passwordError } from '../../password-validation';

interface RoleOption {
    value: UserResponse['role'];
    label: string;
}

const ROLE_OPTIONS: RoleOption[] = [
    { value: 'USER', label: 'User' },
    { value: 'ADMIN', label: 'Admin' },
];

@Component({
    selector: 'streamhog-user-dialog',
    imports: [Modal, Loading, Select],
    templateUrl: './user-dialog.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', './user-dialog.scss'],
})
export class UserDialog implements ModalComponent, OnInit {
    private adminUsersService = inject(AdminUsersService);
    private toastService = inject(ToastService);
    private readonly modal = viewChild.required(Modal);

    user = input<UserResponse | undefined>(undefined);
    isSelf = input(false);

    saved = output<UserResponse>();
    closed = output<void>();

    readonly roleOptions = ROLE_OPTIONS;
    readonly minPasswordLength = MIN_PASSWORD_LENGTH;

    username = signal('');
    role = signal<RoleOption>(ROLE_OPTIONS[0]);
    password = signal('');
    confirmPassword = signal('');
    submitting = signal(false);

    passwordError = computed(() => {
        const optional = !!this.user() && !this.password() && !this.confirmPassword();
        return optional ? undefined : passwordError(this.password(), this.confirmPassword());
    });

    valid = computed(() => this.username().trim().length > 0 && !this.passwordError());

    ngOnInit() {
        const user = this.user();
        if (user) {
            this.username.set(user.username);
            this.role.set(ROLE_OPTIONS.find(it => it.value === user.role) ?? ROLE_OPTIONS[0]);
        }
    }

    submit() {
        const user = this.user();
        const save = user
            ? this.adminUsersService.updateUser(user.id, {
                role: this.role().value,
                password: this.password() || undefined,
            })
            : this.adminUsersService.createUser({
                username: this.username(),
                password: this.password(),
                role: this.role().value,
            });

        this.submitting.set(true);
        save.subscribe({
            next: saved => {
                this.saved.emit(saved);
                this.modal().close();
            },
            error: (error: HttpErrorResponse) => {
                this.submitting.set(false);
                this.toastService.error(errorMessage(error, 'Failed saving user'));
            },
        });
    }

    cancel() {
        this.modal().close();
    }
}
