import { AfterViewInit, Component, ElementRef, input, OnDestroy, signal, viewChild } from '@angular/core';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { LucideArrowLeft, LucideArrowRight } from '@lucide/angular';
import { RestoreScrollDirective } from '../directives/restore-scroll.directive';

@Component({
    selector: 'streamhog-horizontal-scroller',
    imports: [
        LucideArrowLeft,
        LucideArrowRight,
        RestoreScrollDirective,
        CdkScrollable,
    ],
    templateUrl: './horizontal-scroller.html',
    styleUrl: './horizontal-scroller.scss',
})
export class HorizontalScroller implements AfterViewInit, OnDestroy {
    scroller = viewChild.required<ElementRef<HTMLElement>>('scroller');

    header = input<string | null>(null);
    hasScroll = signal(false);
    canScrollLeft = signal(false);
    canScrollRight = signal(false);

    resizeObserver: ResizeObserver | undefined;
    mutationObserver: MutationObserver | undefined;

    ngAfterViewInit() {
        const scroller = this.scroller().nativeElement;

        this.resizeObserver = new ResizeObserver(() => this.updateScrollState());
        this.resizeObserver.observe(scroller);

        this.mutationObserver = new MutationObserver(() => this.updateScrollState());
        this.mutationObserver.observe(scroller, { childList: true });
    }

    ngOnDestroy() {
        this.resizeObserver?.disconnect();
        this.mutationObserver?.disconnect();
    }

    scroll(direction: 'left' | 'right') {
        const scroller = this.scroller().nativeElement;
        const items = [...scroller.children] as HTMLElement[];
        if (items.length == 0) {
            return;
        }

        const scrollerRect = scroller.getBoundingClientRect();

        const fullyVisible = items.map((item) => {
            const rect = item.getBoundingClientRect();
            return rect.left >= scrollerRect.left && rect.right <= scrollerRect.right;
        });
        const numFullyVisible = fullyVisible.reduce((acc, it) => acc + (it ? 1 : 0), 0) || 1;
        const firstVisible = fullyVisible.indexOf(true);

        const targetIndex = direction == 'left'
            ? Math.max(0, firstVisible - numFullyVisible)
            : Math.min(firstVisible + numFullyVisible, items.length - 1);

        items[targetIndex].scrollIntoView({ behavior: 'smooth', inline: 'start', block: 'nearest' });

    }

    updateScrollState() {
        const scroller = this.scroller().nativeElement;
        const maxScrollLeft = scroller.scrollWidth - scroller.clientWidth;

        this.hasScroll.set(maxScrollLeft > 1);
        this.canScrollLeft.set(scroller.scrollLeft > 1);
        this.canScrollRight.set(scroller.scrollLeft < maxScrollLeft - 1);
    }
}

