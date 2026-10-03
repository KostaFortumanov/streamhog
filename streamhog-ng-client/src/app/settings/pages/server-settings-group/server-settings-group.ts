import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { SettingsForm } from '../../components/settings-form/settings-form';
import { ServerSettingsStore } from '../../store/server-settings-store';

@Component({
    selector: 'streamhog-server-settings-group',
    imports: [SettingsForm],
    templateUrl: './server-settings-group.html',
})
export class ServerSettingsGroup {
    private route = inject(ActivatedRoute);
    store = inject(ServerSettingsStore);

    private groupName = toSignal(this.route.params.pipe(map(params => params['group'] as string)));
    groups = computed(() => {
        const group = this.store.findGroup(this.groupName());
        return group ? [group] : undefined;
    });
}
