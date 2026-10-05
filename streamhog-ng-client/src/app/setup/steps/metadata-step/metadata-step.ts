import { Component, computed, inject, output, signal, viewChild } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { LucideArrowRight, LucideCircleCheck, LucideCircleX, LucideFlaskConical } from '@lucide/angular';
import { AdminMetadataService, MetadataValidationResponse, SettingUpdateRequest } from '../../../../api';
import { SettingsForm } from '../../../settings/components/settings-form/settings-form';
import { ServerSettingsStore } from '../../../settings/store/server-settings-store';
import { Loading } from '../../../shared/loading/loading';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../../settings/error-message';

const TMDB_KEY = 'metadata.tmdb_read_access_token';
const OMDB_KEY = 'metadata.omdb_api_key';

@Component({
    selector: 'streamhog-metadata-step',
    imports: [SettingsForm, Loading, LucideArrowRight, LucideFlaskConical, LucideCircleCheck, LucideCircleX],
    providers: [ServerSettingsStore],
    templateUrl: './metadata-step.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', '../step.scss', './metadata-step.scss'],
})
export class MetadataStep {
    private adminMetadataService = inject(AdminMetadataService);
    private toastService = inject(ToastService);
    private readonly form = viewChild(SettingsForm);
    store = inject(ServerSettingsStore);

    done = output<void>();

    groups = computed(() => {
        const group = this.store.findGroup('metadata');
        return group ? [group] : undefined;
    });

    private readonly values = signal<Record<string, string>>({});
    readonly hasKey = computed(() => !!this.values()[TMDB_KEY] || !!this.values()[OMDB_KEY]);

    testing = signal(false);
    readonly busy = computed(() => !this.groups() || this.testing() || this.store.saving());
    validation = signal<MetadataValidationResponse | undefined>(undefined);
    readonly validationResults = computed(() => {
        const validation = this.validation();
        return validation && [
            { name: 'TMDB', status: validation.tmdb },
            { name: 'OMDb', status: validation.omdb },
        ];
    });

    onDraftChange(values: Record<string, string>) {
        this.values.set(values);
        this.validation.set(undefined);
    }

    test() {
        this.testing.set(true);
        this.adminMetadataService.validateKeys({
            tmdbReadAccessToken: this.values()[TMDB_KEY],
            omdbApiKey: this.values()[OMDB_KEY],
        }).subscribe({
            next: validation => {
                this.testing.set(false);
                this.validation.set(validation);
            },
            error: (error: HttpErrorResponse) => {
                this.testing.set(false);
                this.toastService.error(errorMessage(error, 'Failed testing keys'));
            },
        });
    }

    next() {
        const form = this.form();
        if (form?.dirty()) {
            form.submit();
        } else {
            this.done.emit();
        }
    }

    save(updates: SettingUpdateRequest[]) {
        this.store.save(updates, () => this.done.emit());
    }
}
