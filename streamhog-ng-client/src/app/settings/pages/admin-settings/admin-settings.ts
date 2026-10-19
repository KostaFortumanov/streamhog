import { Component, computed, inject } from '@angular/core';
import { SettingsTab, SettingsTabs } from '../../components/settings-tabs/settings-tabs';
import { ServerSettingsStore } from '../../store/server-settings-store';

@Component({
    selector: 'streamhog-admin-settings',
    imports: [SettingsTabs],
    providers: [ServerSettingsStore],
    template: `
        <streamhog-settings-tabs heading="Server settings" [tabs]="tabs()"/>
    `,
})
export class AdminSettings {
    private store = inject(ServerSettingsStore);

    tabs = computed<SettingsTab[] | undefined>(() => this.store.groups.isLoading() ? undefined : [
        { path: 'libraries', label: 'Libraries' },
        { path: 'users', label: 'Users' },
        { path: 'tasks', label: 'Scheduled tasks' },
        ...(this.store.groups.value() ?? []).map(group => ({ path: group.name, label: group.label })),
    ]);
}
