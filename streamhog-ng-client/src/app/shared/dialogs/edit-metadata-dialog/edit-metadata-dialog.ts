import { Component, computed, inject, input, OnInit, output, signal, viewChild } from '@angular/core';
import { LucideLock, LucideLockOpen } from '@lucide/angular';
import { ItemMetadataResponse } from '../../../../api';
import { Modal } from '../../modal/modal';
import { Loading } from '../../loading/loading';
import { Select } from '../../select/select';
import { ModalComponent } from '../../modal/modal.service';
import { ItemActionsService } from '../../item-actions/item-actions.service';
import { ItemActionTarget } from '../../item-actions/item-action-target';

type MetadataField = ItemMetadataResponse['fields'][number];
type EpisodeOrder = ItemMetadataResponse['episodeOrders'][number];
type TvShowStatus = NonNullable<ItemMetadataResponse['status']>;

interface FieldConfig {
    label: string;
    input: 'text' | 'textarea' | 'date' | 'status';
}

interface StatusOption {
    value: TvShowStatus | '';
    label: string;
}

interface EpisodeOrderOption {
    value: EpisodeOrder;
    label: string;
}

const FIELDS: Record<MetadataField, FieldConfig> = {
    TITLE: { label: 'Title', input: 'text' },
    SORT_TITLE: { label: 'Sort title', input: 'text' },
    ORIGINAL_TITLE: { label: 'Original title', input: 'text' },
    OVERVIEW: { label: 'Overview', input: 'textarea' },
    PARENTAL_RATING: { label: 'Parental rating', input: 'text' },
    RELEASE_DATE: { label: 'Release date', input: 'date' },
    STATUS: { label: 'Status', input: 'status' },
};

const STATUS_OPTIONS: StatusOption[] = [
    { value: '', label: 'Unknown' },
    { value: 'CONTINUING', label: 'Continuing' },
    { value: 'ENDED', label: 'Ended' },
    { value: 'CANCELED', label: 'Canceled' },
    { value: 'UPCOMING', label: 'Upcoming' },
];

const EPISODE_ORDER_LABELS: Record<EpisodeOrder, string> = {
    AIRED: 'Aired',
    ABSOLUTE: 'Absolute',
    DVD: 'DVD',
    DIGITAL: 'Digital',
    STORY_ARC: 'Story arc',
    PRODUCTION: 'Production',
    TV: 'TV',
};

@Component({
    selector: 'streamhog-edit-metadata-dialog',
    imports: [Modal, Loading, Select, LucideLock, LucideLockOpen],
    templateUrl: './edit-metadata-dialog.html',
    styleUrl: './edit-metadata-dialog.scss',
})
export class EditMetadataDialog implements ModalComponent, OnInit {
    private itemActionsService = inject(ItemActionsService);
    private readonly modal = viewChild.required(Modal);

    target = input.required<ItemActionTarget>();
    closed = output<void>();

    readonly fieldConfigs = FIELDS;
    readonly statusOptions = STATUS_OPTIONS;

    metadata = signal<ItemMetadataResponse | null>(null);
    values = signal<Partial<Record<MetadataField, string>>>({});
    lockedFields = signal<ReadonlySet<MetadataField>>(new Set());
    episodeOrder = signal<EpisodeOrderOption | undefined>(undefined);
    submitting = signal(false);

    episodeOrderOptions = computed<EpisodeOrderOption[]>(() =>
        (this.metadata()?.episodeOrders ?? []).map(value => ({ value, label: EPISODE_ORDER_LABELS[value] })),
    );

    status = computed(() => STATUS_OPTIONS.find(it => it.value === (this.values().STATUS ?? '')));

    valid = computed(() => !!this.values().TITLE?.trim());

    ngOnInit() {
        this.itemActionsService.findMetadata(this.target()).subscribe({
            next: metadata => {
                this.metadata.set(metadata);
                this.values.set({
                    TITLE: metadata.title,
                    SORT_TITLE: metadata.sortTitle ?? '',
                    ORIGINAL_TITLE: metadata.originalTitle ?? '',
                    OVERVIEW: metadata.overview ?? '',
                    PARENTAL_RATING: metadata.parentalRating ?? '',
                    RELEASE_DATE: metadata.releaseDate ?? '',
                    STATUS: metadata.status ?? '',
                });
                this.lockedFields.set(new Set(metadata.lockedFields));
                this.episodeOrder.set(this.episodeOrderOptions().find(it => it.value === metadata.episodeOrder));
            },
            error: () => this.modal().close(),
        });
    }

    setValue(field: MetadataField, value: string) {
        this.values.update(values => ({ ...values, [field]: value }));
        this.lockedFields.update(locked => new Set(locked).add(field));
    }

    toggleLock(field: MetadataField) {
        this.lockedFields.update(locked => {
            const updated = new Set(locked);
            if (!updated.delete(field)) {
                updated.add(field);
            }
            return updated;
        });
    }

    submit() {
        const values = this.values();
        this.submitting.set(true);
        this.itemActionsService.updateMetadata(this.target(), {
            title: values.TITLE ?? '',
            sortTitle: values.SORT_TITLE || undefined,
            originalTitle: values.ORIGINAL_TITLE || undefined,
            overview: values.OVERVIEW || undefined,
            parentalRating: values.PARENTAL_RATING || undefined,
            releaseDate: values.RELEASE_DATE || undefined,
            status: (values.STATUS as TvShowStatus) || undefined,
            lockedFields: [...this.lockedFields()],
            episodeOrder: this.episodeOrder()?.value,
        }).subscribe({
            next: () => this.modal().close(),
            error: () => this.submitting.set(false),
        });
    }

    cancel() {
        this.modal().close();
    }
}
