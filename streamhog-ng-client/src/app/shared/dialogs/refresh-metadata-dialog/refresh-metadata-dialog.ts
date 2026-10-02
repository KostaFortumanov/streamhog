import { Component, computed, inject, input, output, signal, viewChild } from '@angular/core';
import { Modal } from '../../modal/modal';
import { Loading } from '../../loading/loading';
import { ModalComponent } from '../../modal/modal.service';
import { ItemActionsService } from '../../item-actions/item-actions.service';
import { ItemActionTarget } from '../../item-actions/item-action-target';

const SCOPE_LABELS: Record<ItemActionTarget['type'], string> = {
    LIBRARY: 'this library',
    TV_SHOW: 'this show',
    SEASON: 'this season',
    MOVIE: 'this movie',
    EPISODE: 'this episode',
};

@Component({
    selector: 'streamhog-refresh-metadata-dialog',
    imports: [Modal, Loading],
    templateUrl: './refresh-metadata-dialog.html',
    styleUrl: '../dialogs.scss',
})
export class RefreshMetadataDialog implements ModalComponent {
    private itemActionsService = inject(ItemActionsService);
    private readonly modal = viewChild.required(Modal);

    target = input.required<ItemActionTarget>();
    closed = output<void>();

    replaceMetadata = signal(false);
    replaceImages = signal(false);
    submitting = signal(false);

    scopeLabel = computed(() => SCOPE_LABELS[this.target().type]);

    submit() {
        this.submitting.set(true);
        this.itemActionsService.refresh(this.target(), this.replaceMetadata(), this.replaceImages()).subscribe({
            next: () => this.modal().close(),
            error: () => this.submitting.set(false),
        });
    }

    cancel() {
        this.modal().close();
    }
}
