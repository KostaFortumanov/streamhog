import { Component, inject, input, output, viewChild } from '@angular/core';
import { Menu, MenuItem, MenuTrigger } from '@angular/aria/menu';
import { ConnectedPosition, OverlayModule, ScrollStrategyOptions } from '@angular/cdk/overlay';
import { LucideEllipsisVertical } from '@lucide/angular';

export interface ActionMenuItem<V extends string = string> {
    value: V;
    label: string;
}

const POSITIONS: ConnectedPosition[] = [
    { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top' },
    { originX: 'end', originY: 'top', overlayX: 'end', overlayY: 'bottom' },
    { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top' },
];

@Component({
    selector: 'streamhog-action-menu',
    imports: [MenuTrigger, Menu, MenuItem, OverlayModule, LucideEllipsisVertical],
    templateUrl: './action-menu.html',
    styleUrl: './action-menu.scss',
})
export class ActionMenu<V extends string = string> {
    protected readonly menu = viewChild<Menu<V>>('menu');
    private readonly trigger = viewChild.required(MenuTrigger);

    protected readonly scrollStrategy = inject(ScrollStrategyOptions).close();
    protected readonly positions = POSITIONS;

    items = input.required<ActionMenuItem<V>[]>();
    label = input('More actions');

    selected = output<V>();

    onItemSelected(value: V) {
        this.close();
        this.selected.emit(value);
    }

    onOutsideClick(event: MouseEvent) {
        if (!this.trigger().element.contains(event.target as Node)) {
            this.trigger().close();
        }
    }

    private close() {
        this.trigger().close();
        this.trigger().element.focus();
    }
}
