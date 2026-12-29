import { Component } from '@angular/core';
import { SettingsTab, SettingsTabs } from '../settings/components/settings-tabs/settings-tabs';
import { ActivityFeed } from './activity-feed';

@Component({
    selector: 'streamhog-dashboard',
    imports: [SettingsTabs],
    providers: [ActivityFeed],
    template: `
        <streamhog-settings-tabs heading="Dashboard" [tabs]="tabs"/>
    `,
})
export class Dashboard {
    tabs: SettingsTab[] = [
        { path: 'overview', label: 'Overview' },
        { path: 'activity', label: 'Activity' },
    ];
}
