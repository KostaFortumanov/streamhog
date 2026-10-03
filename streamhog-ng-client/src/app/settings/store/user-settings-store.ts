import { inject, Injectable } from '@angular/core';
import { SettingsService, SettingUpdateRequest } from '../../../api';
import { SettingsStore } from './settings-store';

@Injectable()
export class UserSettingsStore extends SettingsStore {
    private settingsService = inject(SettingsService);

    protected load() {
        return this.settingsService.findUserSettings();
    }

    protected persist(updates: SettingUpdateRequest[]) {
        return this.settingsService.saveUserSettings(updates);
    }
}
