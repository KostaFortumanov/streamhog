import { Component, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { LucidePlay } from '@lucide/angular';
import { interval, startWith, Subject, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { LibraryItemResponse } from '../../../../api';
import { Backdrop } from '../../../shared/backdrop/backdrop';
import { NgOptimizedImage } from '@angular/common';
import { Ratings } from '../../../shared/ratings/ratings';
import { QuicklinkDirective } from 'ngx-quicklink';

@Component({
    selector: 'streamhog-home-carousel',
    imports: [
        RouterLink,
        QuicklinkDirective,
        LucidePlay,
        Backdrop,
        NgOptimizedImage,
        Ratings,
    ],
    templateUrl: './home-carousel.html',
    styleUrl: './home-carousel.scss',
})
export class HomeCarousel implements OnInit {
    destroyRef = inject(DestroyRef);
    autoplay$ = new Subject<void>();

    items = input<LibraryItemResponse[]>([]);

    activeIndex = signal(0);
    duration = signal(5000);

    ngOnInit() {
        this.autoplay$.pipe(
            startWith(undefined),
            switchMap(() => interval(this.duration())),
            takeUntilDestroyed(this.destroyRef),
        ).subscribe(() => {
            this.activeIndex.update(it => (it + 1) % this.items().length);
        });
    }

    setActiveSlide(index: number) {
        if (this.activeIndex() !== index) {
            this.activeIndex.set(index);
            this.autoplay$.next();
        }
    }
}
