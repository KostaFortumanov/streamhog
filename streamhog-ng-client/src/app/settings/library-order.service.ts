import { inject, Injectable, WritableResource } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ToastService } from '../layout/toasts/toast.service';
import { ItemActionsService } from '../shared/item-actions/item-actions.service';
import { errorMessage } from './error-message';

@Injectable({ providedIn: 'root' })
export class LibraryOrderService {
    private toastService = inject(ToastService);
    private itemActionsService = inject(ItemActionsService);

    move<T extends { id: number }>(
        libraries: WritableResource<T[] | undefined>,
        index: number,
        offset: -1 | 1,
        save: (ids: number[]) => Observable<unknown>,
    ) {
        const reordered = [...libraries.value() ?? []];
        const target = index + offset;
        if (target < 0 || target >= reordered.length) {
            return;
        }
        [reordered[index], reordered[target]] = [reordered[target], reordered[index]];
        libraries.set(reordered);

        save(reordered.map(it => it.id)).subscribe({
            next: () => this.itemActionsService.notifyChanged(),
            error: (error: HttpErrorResponse) => {
                this.toastService.error(errorMessage(error, 'Failed saving library order'));
                libraries.reload();
            },
        });
    }
}
