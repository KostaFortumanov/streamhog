import { effect, inject, untracked } from '@angular/core';
import { ItemActionsService } from './item-actions.service';

export function reloadOnItemActions(...resources: { reload(): unknown }[]) {
    const version = inject(ItemActionsService).version;
    let lastVersion = untracked(version);

    effect(() => {
        const current = version();
        if (current !== lastVersion) {
            lastVersion = current;
            untracked(() => resources.forEach(resource => resource.reload()));
        }
    });
}
