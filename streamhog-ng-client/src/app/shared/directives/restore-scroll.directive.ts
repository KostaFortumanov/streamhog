import { AfterViewInit, DestroyRef, Directive, ElementRef, inject, OnDestroy, OnInit } from '@angular/core';
import { NavigationEnd, NavigationStart, Router } from '@angular/router';
import { ScrollPositionService } from './scroll-position.service';
import { filter } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

@Directive({
    selector: '[restoreScroll]',
})
export class RestoreScrollDirective implements OnInit, AfterViewInit, OnDestroy {
    private readonly service = inject(ScrollPositionService);
    private readonly router = inject(Router);
    private readonly elementRef = inject<ElementRef<HTMLElement>>(ElementRef);
    private readonly destroyRef = inject(DestroyRef);

    private restoreRef = 0;

    ngOnInit() {
        this.router.events.pipe(
            filter((event) => event instanceof NavigationStart),
            takeUntilDestroyed(this.destroyRef),
        ).subscribe(() => this.saveScrollState());

        this.router.events.pipe(
            filter((event) => event instanceof NavigationEnd),
            takeUntilDestroyed(this.destroyRef),
        ).subscribe(() => this.restoreScrollState());
    }

    ngAfterViewInit() {
        this.restoreScrollState();
    }

    ngOnDestroy() {
        cancelAnimationFrame(this.restoreRef);
        this.saveScrollState();
    }

    private restoreScrollState() {
        if (this.navigationTrigger() != 'popstate') {
            return;
        }
        const saved = this.service.get(this.getKey());
        if (!saved) {
            return;
        }

        const node = this.elementRef.nativeElement;
        const start = performance.now();
        const maxWait = 1000;

        const attempt = () => {
            node.scroll({ left: saved.left, top: saved.top, behavior: 'instant' });

            const reached =
                node.scrollTop >= saved.top - 1 && node.scrollLeft >= saved.left - 1;

            if (!reached && performance.now() - start < maxWait) {
                this.restoreRef = requestAnimationFrame(attempt);
            }
        };

        this.restoreRef = requestAnimationFrame(attempt);
    }

    private navigationTrigger(): 'imperative' | 'popstate' | 'hashchange' {
        return (this.router.currentNavigation() ?? this.router.lastSuccessfulNavigation())?.trigger ?? 'imperative';
    }

    private saveScrollState() {
        const element = this.elementRef.nativeElement;
        this.service.set(this.getKey(), { top: element.scrollTop, left: element.scrollLeft });
    }

    private getKey() {
        const element = this.elementRef.nativeElement;
        return `${this.router.url}-${this.getXPath(element)}`;
    }

    private getXPath(element: HTMLElement | null): string {
        if (element) {
            const sameTagElements = Array.from(element.parentElement?.children ?? [])
                .filter(sib => sib.nodeName === element.nodeName);
            const tag = element.nodeName.toLowerCase();
            const position = sameTagElements.length > 1 ? `[${sameTagElements.indexOf(element) + 1}]` : '';
            return `${this.getXPath(element.parentElement)}/${tag}${position}`;
        } else {
            return '';
        }
    }
}
