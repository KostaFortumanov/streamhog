import { afterNextRender, Component, ElementRef, input, output, viewChild } from '@angular/core';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { LucideX } from '@lucide/angular';

let nextId = 0;

@Component({
    selector: 'streamhog-modal',
    imports: [CdkScrollable, LucideX],
    templateUrl: './modal.html',
    styleUrl: './modal.scss',
})
export class Modal {
    private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

    heading = input.required<string>();
    size = input<'small' | 'large'>('small');

    closed = output<void>();

    protected readonly headingId = `streamhog-modal-heading-${nextId++}`;

    private popupOpenOnEscape = false;

    constructor() {
        afterNextRender(() => {
            const dialog = this.dialog().nativeElement;
            dialog.addEventListener('keydown', event => {
                if (event.key === 'Escape') {
                    this.popupOpenOnEscape = !!dialog.querySelector('[role="combobox"][aria-expanded="true"]');
                }
            }, { capture: true });
            dialog.showModal();
        });
    }

    close() {
        this.dialog().nativeElement.close();
    }

    onCancel(event: Event) {
        if (this.popupOpenOnEscape) {
            event.preventDefault();
            this.popupOpenOnEscape = false;
        }
    }

    onBackdropClick(event: MouseEvent) {
        if (event.target === this.dialog().nativeElement) {
            this.close();
        }
    }
}
