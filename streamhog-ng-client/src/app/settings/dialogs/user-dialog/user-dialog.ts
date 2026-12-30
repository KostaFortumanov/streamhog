import { Component, computed, inject, input, OnInit, output, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import {
    AdminLibrariesService,
    AdminUsersService,
    ParentalRatingsService,
    UserPermission,
    UserResponse,
    UserRole,
} from '../../../../api';
import { Modal } from '../../../shared/modal/modal';
import { ModalComponent } from '../../../shared/modal/modal.service';
import { Loading } from '../../../shared/loading/loading';
import { Select } from '../../../shared/select/select';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../error-message';
import { parentalLimitOption, parentalLimitOptions } from '../../parental-limits';
import { PERMISSION_OPTIONS } from '../../user-permissions';
import { MIN_PASSWORD_LENGTH, passwordError } from '../../password-validation';

interface RoleOption {
    value: UserRole;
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
    styleUrl: './user-dialog.scss',
})
export class UserDialog implements ModalComponent, OnInit {
    private adminUsersService = inject(AdminUsersService);
    private adminLibrariesService = inject(AdminLibrariesService);
    private parentalRatingsService = inject(ParentalRatingsService);
    private toastService = inject(ToastService);
    private readonly modal = viewChild.required(Modal);

    user = input<UserResponse | undefined>(undefined);
    isSelf = input(false);

    saved = output<UserResponse>();
    closed = output<void>();

    readonly roleOptions = ROLE_OPTIONS;
    readonly permissionOptions = PERMISSION_OPTIONS;
    readonly minPasswordLength = MIN_PASSWORD_LENGTH;

    username = signal('');
    role = signal<RoleOption>(ROLE_OPTIONS[0]);
    permissions = signal<ReadonlySet<UserPermission>>(new Set());
    allLibraries = signal(true);
    libraryIds = signal<ReadonlySet<number>>(new Set());
    maxParentalAge = signal<number | undefined>(undefined);
    allowUnrated = signal(false);
    password = signal('');
    confirmPassword = signal('');
    submitting = signal(false);

    libraries = rxResource({ stream: () => this.adminLibrariesService.findLibraries() });
    parentalRatings = rxResource({ stream: () => this.parentalRatingsService.findParentalRatings() });

    private loadedRatings = computed(() => this.parentalRatings.hasValue() ? this.parentalRatings.value() : []);
    parentalLimitOptions = computed(() => parentalLimitOptions(this.loadedRatings()));
    parentalLimit = computed(() => {
        const age = this.maxParentalAge();
        return this.parentalLimitOptions().find(it => it.age === age)
            ?? parentalLimitOption(age, this.loadedRatings());
    });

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
            this.permissions.set(new Set(user.permissions));
            this.allLibraries.set(user.allLibraries);
            this.libraryIds.set(new Set(user.libraryIds));
            this.maxParentalAge.set(user.maxParentalAge ?? undefined);
            this.allowUnrated.set(user.allowUnrated);
        }
    }

    setPermission(permission: UserPermission, enabled: boolean) {
        this.permissions.update(permissions => withItem(permissions, permission, enabled));
    }

    setLibrary(id: number, enabled: boolean) {
        this.libraryIds.update(ids => withItem(ids, id, enabled));
    }

    submit() {
        const user = this.user();
        const access = {
            role: this.role().value,
            permissions: [...this.permissions()],
            allLibraries: this.allLibraries(),
            libraryIds: [...this.libraryIds()],
            maxParentalAge: this.maxParentalAge(),
            allowUnrated: this.allowUnrated(),
        };
        const save = user
            ? this.adminUsersService.updateUser(user.id, {
                ...access,
                password: this.password() || undefined,
            })
            : this.adminUsersService.createUser({
                username: this.username(),
                password: this.password(),
                ...access,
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

function withItem<T>(items: ReadonlySet<T>, item: T, included: boolean): ReadonlySet<T> {
    const updated = new Set(items);
    if (included) {
        updated.add(item);
    } else {
        updated.delete(item);
    }
    return updated;
}
