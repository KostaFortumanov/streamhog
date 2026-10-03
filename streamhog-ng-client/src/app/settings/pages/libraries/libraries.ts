import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { NgOptimizedImage } from '@angular/common';
import {
    LucideArrowDown,
    LucideArrowUp,
    LucideClapperboard,
    LucidePencil,
    LucidePlus,
    LucideRefreshCw,
    LucideTrash2,
    LucideTv,
} from '@lucide/angular';
import { AdminLibrariesService, LibrarySettingsResponse } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { ModalService } from '../../../shared/modal/modal.service';
import { ToastService } from '../../../layout/toasts/toast.service';
import { ItemActionsService } from '../../../shared/item-actions/item-actions.service';
import { RefreshMetadataDialog } from '../../../shared/dialogs/refresh-metadata-dialog/refresh-metadata-dialog';
import { ConfirmDialog } from '../../../shared/dialogs/confirm-dialog/confirm-dialog';
import { DateFormatPipe } from '../../../shared/pipes/date-format-pipe';
import { LibraryDialog } from '../../dialogs/library-dialog/library-dialog';
import { errorMessage } from '../../error-message';
import { LibraryOrderService } from '../../library-order.service';

@Component({
    selector: 'streamhog-libraries-settings',
    imports: [
        NgOptimizedImage,
        Loading,
        DateFormatPipe,
        LucidePlus,
        LucidePencil,
        LucideTrash2,
        LucideRefreshCw,
        LucideArrowUp,
        LucideArrowDown,
        LucideTv,
        LucideClapperboard,
    ],
    templateUrl: './libraries.html',
    styleUrl: './libraries.scss',
})
export class LibrariesSettings {
    private adminLibrariesService = inject(AdminLibrariesService);
    private modalService = inject(ModalService);
    private toastService = inject(ToastService);
    private itemActionsService = inject(ItemActionsService);
    private libraryOrderService = inject(LibraryOrderService);

    libraries = rxResource({ stream: () => this.adminLibrariesService.findLibraries() });

    add() {
        this.openDialog(undefined);
    }

    edit(library: LibrarySettingsResponse) {
        this.openDialog(library);
    }

    scan(library: LibrarySettingsResponse) {
        this.modalService.open(RefreshMetadataDialog, { target: { type: 'LIBRARY', id: library.id } });
    }

    remove(library: LibrarySettingsResponse) {
        const ref = this.modalService.open(ConfirmDialog, {
            heading: 'Delete library',
            message: `Delete "${library.title}" with all its items, metadata and watch history? Files on disk are not touched.`,
            confirmLabel: 'Delete',
        });
        ref.instance.confirmed.subscribe(() => {
            this.adminLibrariesService.deleteLibrary(library.id).subscribe({
                next: () => {
                    this.toastService.success(`Deleted ${library.title}`);
                    this.changed();
                },
                error: (error: HttpErrorResponse) =>
                    this.toastService.error(errorMessage(error, 'Failed deleting library')),
            });
        });
    }

    move(index: number, offset: -1 | 1) {
        this.libraryOrderService.move(this.libraries, index, offset,
            ids => this.adminLibrariesService.reorderLibraries({ ids }));
    }

    private openDialog(library: LibrarySettingsResponse | undefined) {
        const ref = this.modalService.open(LibraryDialog, { library });
        ref.instance.saved.subscribe(saved => {
            this.toastService.success(library ? `Saved ${saved.title}` : `Added ${saved.title}, scan it to import its items`);
            this.changed();
        });
    }

    private changed() {
        this.libraries.reload();
        this.itemActionsService.notifyChanged();
    }
}
