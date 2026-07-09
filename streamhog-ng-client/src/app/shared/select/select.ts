import {
    afterRenderEffect,
    booleanAttribute,
    ChangeDetectionStrategy,
    Component,
    computed,
    inject,
    input,
    model,
    output,
    signal,
    viewChild,
} from '@angular/core';
import { Combobox, ComboboxPopup, ComboboxWidget } from '@angular/aria/combobox';
import { Listbox, Option } from '@angular/aria/listbox';
import { OverlayModule, ScrollStrategyOptions } from '@angular/cdk/overlay';
import { LucideCheck, LucideChevronDown } from '@lucide/angular';

@Component({
    selector: 'streamhog-select',
    imports: [
        Combobox,
        ComboboxPopup,
        ComboboxWidget,
        Listbox,
        Option,
        OverlayModule,
        LucideChevronDown,
        LucideCheck,
    ],
    templateUrl: './select.html',
    styleUrl: './select.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Select<T> {
    private readonly listbox = viewChild(Listbox);

    readonly scrollStrategy = inject(ScrollStrategyOptions).close();

    options = input.required<T[]>();
    bindLabel = input<keyof T | null>(null);
    disabled = input(false, { transform: booleanAttribute });

    value = model<T | undefined>(undefined);
    change = output<T>();

    expanded = signal(false);

    selectedValues = computed<T[]>(() => {
        const value = this.value();
        return value === undefined ? [] : [value];
    });

    label = computed(() => {
        const bindLabel = this.bindLabel();
        const value = this.value();
        if (bindLabel && value) {
            return value[bindLabel];
        } else {
            return this.value();
        }
    });

    constructor() {
        afterRenderEffect(() => {
            this.listbox()?.scrollActiveItemIntoView();
        });
    }

    onListboxValue(values: T[]) {
        if (values.length === 0) {
            return;
        }

        const selected = values[values.length - 1];
        this.value.set(selected);
        this.change.emit(selected);
        this.expanded.set(false);
    }
}
