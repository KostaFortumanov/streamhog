import { afterNextRender, Component, ElementRef, input, output, viewChild } from '@angular/core';
import { LucideX } from '@lucide/angular';

let nextId = 0;

@Component({
    selector: 'streamhog-modal',
    imports: [LucideX],
    templateUrl: './modal.html',
    styleUrl: './modal.scss',
})
export class Modal {
    private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

    heading = input.required<string>();
    size = input<'small' | 'large'>('small');

    closed = output<void>();

    protected readonly headingId = `streamhog-modal-heading-${nextId++}`;

    constructor() {
        afterNextRender(() => this.dialog().nativeElement.showModal());
    }

    close() {
        this.dialog().nativeElement.close();
    }

    onBackdropClick(event: MouseEvent) {
        if (event.target === this.dialog().nativeElement) {
            this.close();
        }
    }
}
