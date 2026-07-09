import { Component, inject } from '@angular/core';
import { LucideCircleAlert, LucideCircleCheck, LucideCircleX, LucideX } from '@lucide/angular';
import { AsyncPipe } from '@angular/common';
import { ToastService } from './toast.service';

@Component({
    selector: 'streamhog-toasts',
    imports: [
        LucideCircleX,
        LucideCircleCheck,
        LucideCircleAlert,
        LucideX,
        AsyncPipe,
    ],
    templateUrl: './toasts.html',
    styleUrl: './toasts.scss',
})
export class Toasts {
    toastService = inject(ToastService);
}
