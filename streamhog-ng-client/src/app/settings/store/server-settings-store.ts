import { inject, Injectable } from '@angular/core';
import { AdminSettingsService, SettingUpdateRequest } from '../../../api';
import { SettingsStore } from './settings-store';

@Injectable()
export class ServerSettingsStore extends SettingsStore {
    private adminSettingsService = inject(AdminSettingsService);

    protected load() {
        return this.adminSettingsService.findServerSettings();
    }

    protected persist(updates: SettingUpdateRequest[]) {
        return this.adminSettingsService.saveServerSettings(updates);
    }
}
