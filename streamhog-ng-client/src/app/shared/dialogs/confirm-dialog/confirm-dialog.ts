import { Component, input, output, viewChild } from '@angular/core';
import { Modal } from '../../modal/modal';
import { ModalComponent } from '../../modal/modal.service';

@Component({
    selector: 'streamhog-confirm-dialog',
    imports: [Modal],
    templateUrl: './confirm-dialog.html',
    styleUrl: '../dialogs.scss',
})
export class ConfirmDialog implements ModalComponent {
    private readonly modal = viewChild.required(Modal);

    heading = input.required<string>();
    message = input.required<string>();
    confirmLabel = input('Confirm');

    confirmed = output<void>();
    closed = output<void>();

    confirm() {
        this.confirmed.emit();
        this.modal().close();
    }

    cancel() {
        this.modal().close();
    }
}
