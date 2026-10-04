import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { LucidePencil, LucideShieldUser, LucideTrash2, LucideUserPlus, LucideUserRound } from '@lucide/angular';
import { AdminUsersService, UserResponse } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { ModalService } from '../../../shared/modal/modal.service';
import { ToastService } from '../../../layout/toasts/toast.service';
import { ConfirmDialog } from '../../../shared/dialogs/confirm-dialog/confirm-dialog';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { AuthProvider } from '../../../service/auth-provider';
import { UserDialog } from '../../dialogs/user-dialog/user-dialog';
import { errorMessage } from '../../error-message';

@Component({
    selector: 'streamhog-users-settings',
    imports: [Loading, DateFormatPipe, LucideUserPlus, LucidePencil, LucideTrash2, LucideUserRound, LucideShieldUser],
    templateUrl: './users.html',
    styleUrl: './users.scss',
})
export class UsersSettings {
    private adminUsersService = inject(AdminUsersService);
    private modalService = inject(ModalService);
    private toastService = inject(ToastService);
    private authProvider = inject(AuthProvider);

    users = rxResource({ stream: () => this.adminUsersService.findUsers() });
    currentUsername = this.authProvider.username;

    add() {
        this.openDialog(undefined);
    }

    edit(user: UserResponse) {
        this.openDialog(user);
    }

    remove(user: UserResponse) {
        const ref = this.modalService.open(ConfirmDialog, {
            heading: 'Delete user',
            message: `Delete "${user.username}" with their watch history and settings? This can't be undone.`,
            confirmLabel: 'Delete',
        });
        ref.instance.confirmed.subscribe(() => {
            this.adminUsersService.deleteUser(user.id).subscribe({
                next: () => {
                    this.toastService.success(`Deleted ${user.username}`);
                    this.users.reload();
                },
                error: (error: HttpErrorResponse) =>
                    this.toastService.error(errorMessage(error, 'Failed deleting user')),
            });
        });
    }

    private openDialog(user: UserResponse | undefined) {
        const ref = this.modalService.open(UserDialog, {
            user,
            isSelf: !!user && user.username === this.currentUsername(),
        });
        ref.instance.saved.subscribe(saved => {
            this.toastService.success(user ? `Saved ${saved.username}` : `Added ${saved.username}`);
            this.users.reload();
        });
    }
}
