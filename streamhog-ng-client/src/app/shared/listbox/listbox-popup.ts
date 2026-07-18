import { afterRenderEffect, Component, computed, inject, input, output, viewChild } from '@angular/core';
import { Combobox, ComboboxPopup, ComboboxWidget } from '@angular/aria/combobox';
import { Listbox, Option } from '@angular/aria/listbox';
import {
    CdkConnectedOverlay,
    CdkConnectedOverlayConfig,
    ConnectedPosition,
    OverlayModule,
    ScrollStrategyOptions,
} from '@angular/cdk/overlay';
import { LucideCheck } from '@lucide/angular';

const ABOVE_POSITIONS: ConnectedPosition[] = [
    { originX: 'end', originY: 'top', overlayX: 'start', overlayY: 'bottom' },
    { originX: 'start', originY: 'top', overlayX: 'start', overlayY: 'bottom' },
];

@Component({
    selector: 'streamhog-listbox-popup',
    imports: [ComboboxPopup, ComboboxWidget, Listbox, Option, OverlayModule, LucideCheck],
    templateUrl: './listbox-popup.html',
    styleUrl: './listbox-popup.scss',
})
export class ListboxPopup<T> {
    private readonly listbox = viewChild(Listbox);
    private readonly overlay = viewChild(CdkConnectedOverlay);

    readonly scrollStrategy = inject(ScrollStrategyOptions).close();

    combobox = input.required<Combobox>();
    options = input.required<T[]>();
    bindLabel = input<keyof T | null>(null);
    value = input<T | undefined>(undefined);
    matchWidth = input<boolean>(true);
    placement = input<'above' | 'below'>('below');

    change = output<T>();

    expanded = computed(() => this.combobox().expanded());

    selectedValues = computed<T[]>(() => {
        const value = this.value();
        return value === undefined ? [] : [value];
    });

    overlayConfig = computed<CdkConnectedOverlayConfig>(() => ({
        origin: this.combobox().element,
        usePopover: 'inline',
        scrollStrategy: this.scrollStrategy,
        matchWidth: this.matchWidth(),
        positions: this.placement() === 'above' ? ABOVE_POSITIONS : undefined,
        push: true,
        growAfterOpen: true,
        viewportMargin: 8,
    }));

    constructor() {
        afterRenderEffect(() => {
            if (this.expanded()) {
                this.overlay()?.overlayRef?.updatePosition();
                this.listbox()?.scrollActiveItemIntoView();
            }
        });
    }

    onListboxValue(values: T[]) {
        if (values.length === 0) {
            return;
        }

        this.change.emit(values[values.length - 1]);
        this.close();
    }

    close() {
        this.combobox().expanded.set(false);
    }
}
