import { Component, computed, inject } from '@angular/core';
import { SettingsTab, SettingsTabs } from '../../components/settings-tabs/settings-tabs';
import { UserSettingsStore } from '../../store/user-settings-store';

@Component({
    selector: 'streamhog-user-settings',
    imports: [SettingsTabs],
    providers: [UserSettingsStore],
    template: `
        <streamhog-settings-tabs heading="My settings" [tabs]="tabs()"/>`,
})
export class UserSettings {
    private store = inject(UserSettingsStore);

    tabs = computed<SettingsTab[] | undefined>(() => this.store.groups.isLoading() ? undefined : [
        ...(this.store.groups.value() ?? []).map(group => ({ path: group.name, label: group.label })),
        { path: 'libraries', label: 'Libraries' },
        { path: 'password', label: 'Password' },
    ]);
}
