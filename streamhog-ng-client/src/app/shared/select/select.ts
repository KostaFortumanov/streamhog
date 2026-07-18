import { booleanAttribute, Component, computed, input, model, output } from '@angular/core';
import { Combobox } from '@angular/aria/combobox';
import { OverlayModule } from '@angular/cdk/overlay';
import { LucideChevronDown } from '@lucide/angular';
import { ListboxPopup } from '../listbox/listbox-popup';

@Component({
    selector: 'streamhog-select',
    imports: [
        Combobox,
        OverlayModule,
        LucideChevronDown,
        ListboxPopup,
    ],
    templateUrl: './select.html',
    styleUrl: './select.scss',
})
export class Select<T> {
    options = input.required<T[]>();
    bindLabel = input<keyof T | null>(null);
    disabled = input(false, { transform: booleanAttribute });

    value = model<T | undefined>(undefined);
    change = output<T>();

    label = computed(() => {
        const bindLabel = this.bindLabel();
        const value = this.value();
        if (bindLabel && value) {
            return value[bindLabel];
        } else {
            return this.value();
        }
    });

    onChange(selected: T) {
        this.value.set(selected);
        this.change.emit(selected);
    }
}
