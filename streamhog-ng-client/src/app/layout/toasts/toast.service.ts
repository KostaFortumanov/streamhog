import { inject, Injectable, signal } from '@angular/core';
import {
    animationFrameScheduler,
    distinctUntilChanged,
    endWith,
    filter,
    finalize,
    interval,
    map,
    Observable,
    scan,
    takeWhile,
} from 'rxjs';
import { NavigationEnd, Router } from '@angular/router';

@Injectable({ providedIn: 'root' })
export class ToastService {
    private router = inject(Router);
    private readonly _toasts = signal<Toast[]>([]);
    private id = 1;

    readonly toasts = this._toasts.asReadonly();

    constructor() {
        this.router.events.pipe(
            filter(event => event instanceof NavigationEnd),
            map(event => event.urlAfterRedirects.split('?')[0]),
            distinctUntilChanged(),
        ).subscribe(() => {
            this._toasts.update(it => it.filter(toast => !toast.removeOnRouteChange));
            if (this._toasts().length == 0) {
                this.id = 1;
            }
        });
    }

    success(message: string, { title, duration, removeOnRouteChange }: ToastOptions = {}) {
        this.open(title ?? 'Success', message, 'success', duration ?? 3000, removeOnRouteChange ?? true);
    }

    error(message: string, { title, duration, removeOnRouteChange }: ToastOptions = {}) {
        this.open(title ?? 'Error', message, 'error', duration ?? 3000, removeOnRouteChange ?? true);
    }

    warning(message: string, { title, duration, removeOnRouteChange }: ToastOptions = {}) {
        this.open(title ?? 'Warning', message, 'warning', duration ?? 3000, removeOnRouteChange ?? true);
    }

    private open(title: string, message: string, type: ToastType, duration: number, removeOnRouteChange: boolean) {
        const id = this.id++;

        const progress = interval(0, animationFrameScheduler).pipe(
            map(() => Date.now()),
            scan(startTime => startTime),
            map(startTime => 100 * (1 - (Date.now() - startTime) / duration)),
            takeWhile(progress => progress > 0),
            endWith(0),
            finalize(() => this.remove(id)),
        );

        const toast: Toast = {
            id,
            title,
            message,
            type,
            progress,
            removeOnRouteChange,
        };

        this._toasts.update(it => [...it, toast]);
    }

    close(toast: Toast) {
        this.remove(toast.id);
    }

    private remove(id: number) {
        this._toasts.update(it => it.filter(it => it.id !== id));
        if (this._toasts().length == 0) {
            this.id = 1;
        }
    }
}

type ToastType = 'success' | 'error' | 'warning';

interface Toast {
    id: number;
    title: string;
    message: string;
    type: ToastType;
    removeOnRouteChange: boolean;
    progress: Observable<number>;
}

interface ToastOptions {
    title?: string;
    duration?: number;
    removeOnRouteChange?: boolean;
}
