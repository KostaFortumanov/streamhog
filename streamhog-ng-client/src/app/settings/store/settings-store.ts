import { inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { SettingsGroupResponse, SettingUpdateRequest } from '../../../api';
import { ToastService } from '../../layout/toasts/toast.service';
import { errorMessage } from '../error-message';

export abstract class SettingsStore {
    private toastService = inject(ToastService);

    readonly groups = rxResource({ stream: () => this.load() });
    readonly saving = signal(false);

    protected abstract load(): Observable<SettingsGroupResponse[]>;

    protected abstract persist(updates: SettingUpdateRequest[]): Observable<SettingsGroupResponse[]>;

    findGroup(name: string | undefined): SettingsGroupResponse | undefined {
        return this.groups.value()?.find(group => group.name === name);
    }

    save(updates: SettingUpdateRequest[], onSaved?: () => void) {
        this.saving.set(true);
        this.persist(updates).subscribe({
            next: groups => {
                this.groups.set(groups);
                this.saving.set(false);
                this.toastService.success('Settings saved');
                onSaved?.();
            },
            error: (error: HttpErrorResponse) => {
                this.saving.set(false);
                this.toastService.error(errorMessage(error, 'Failed saving settings'));
            },
        });
    }
}
