import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { LucideArrowDown, LucideArrowUp, LucideClapperboard, LucideRotateCcw, LucideTv } from '@lucide/angular';
import { LibraryService } from '../../../../api';
import { Loading } from '../../../shared/loading/loading';
import { ToastService } from '../../../layout/toasts/toast.service';
import { ItemActionsService } from '../../../shared/item-actions/item-actions.service';
import { LibraryOrderService } from '../../library-order.service';

@Component({
    selector: 'streamhog-user-libraries',
    imports: [Loading, LucideArrowUp, LucideArrowDown, LucideRotateCcw, LucideTv, LucideClapperboard],
    templateUrl: './user-libraries.html',
    styleUrl: './user-libraries.scss',
})
export class UserLibraries {
    private libraryService = inject(LibraryService);
    private toastService = inject(ToastService);
    private itemActionsService = inject(ItemActionsService);
    private libraryOrderService = inject(LibraryOrderService);

    libraries = rxResource({ stream: () => this.libraryService.findAll() });

    move(index: number, offset: -1 | 1) {
        this.libraryOrderService.move(this.libraries, index, offset,
            ids => this.libraryService.saveLibraryOrder({ ids }));
    }

    reset() {
        this.libraryService.resetLibraryOrder().subscribe({
            next: () => {
                this.toastService.success('Library order reset');
                this.libraries.reload();
                this.itemActionsService.notifyChanged();
            },
            error: () => this.toastService.error('Failed resetting library order'),
        });
    }
}
