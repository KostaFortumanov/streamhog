import { Component, inject } from '@angular/core';
import { LucideCircleExclamationPoint, LucideCircleCheck, LucideCircleX, LucideX } from '@lucide/angular';
import { AsyncPipe } from '@angular/common';
import { ToastService } from './toast.service';

@Component({
    selector: 'streamhog-toasts',
    imports: [
        LucideCircleX,
        LucideCircleCheck,
        LucideCircleExclamationPoint,
        LucideX,
        AsyncPipe,
    ],
    templateUrl: './toasts.html',
    styleUrl: './toasts.scss',
})
export class Toasts {
    toastService = inject(ToastService);
}
