import { afterRenderEffect, Component, effect, inject, input, viewChildren } from '@angular/core';
import { ActivatedRoute, NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { Tab, TabContent, TabList, TabPanel, Tabs } from '@angular/aria/tabs';
import { Loading } from '../../../shared/loading/loading';
import { filter, map, startWith } from 'rxjs';

export interface SettingsTab {
    path: string;
    label: string;
}

@Component({
    selector: 'streamhog-settings-tabs',
    imports: [RouterOutlet, Tabs, TabList, Tab, TabPanel, TabContent, Loading],
    templateUrl: './settings-tabs.html',
    styleUrl: './settings-tabs.scss',
})
export class SettingsTabs {
    private router = inject(Router);
    private route = inject(ActivatedRoute);
    private readonly tabPanels = viewChildren(TabPanel);

    heading = input.required<string>();
    tabs = input.required<SettingsTab[] | undefined>();

    activeTab = toSignal(this.router.events.pipe(
        filter(event => event instanceof NavigationEnd),
        startWith(null),
        map(() => this.route.firstChild?.snapshot?.url[0]?.path),
    ));

    constructor() {
        effect(() => {
            const tabs = this.tabs();
            const activeTab = this.activeTab();
            if (tabs && activeTab && !tabs.some(tab => tab.path === activeTab)) {
                this.router.navigate(['.'], { relativeTo: this.route, replaceUrl: true });
            }
        });

        afterRenderEffect({
            write: () => this.tabPanels()
                .filter(panel => panel.visible())
                .forEach(panel => panel.element.setAttribute('tabindex', '-1')),
        });
    }

    onTabChange(path: string | undefined) {
        if (path && path !== this.activeTab()) {
            this.router.navigate([path], { relativeTo: this.route });
        }
    }
}
