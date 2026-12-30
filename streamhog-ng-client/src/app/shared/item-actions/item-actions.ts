import {
    Component,
    computed,
    DestroyRef,
    effect,
    inject,
    input,
    linkedSignal,
    output,
    signal,
    untracked,
} from '@angular/core';
import { LucideCheck } from '@lucide/angular';
import { ActionMenu, ActionMenuItem } from '../menu/action-menu';
import { ModalService } from '../modal/modal.service';
import { RefreshMetadataDialog } from '../dialogs/refresh-metadata-dialog/refresh-metadata-dialog';
import { ChangeImagesDialog } from '../dialogs/change-images-dialog/change-images-dialog';
import { ItemActionsService } from './item-actions.service';
import { AuthProvider } from '../../service/auth-provider';
import {
    allowedImageTypes,
    canMarkWatched,
    ItemActionTarget,
    supportsIdentify,
    supportsMetadataEdit,
    supportsSubtitles,
    targetKey,
} from './item-action-target';
import { SubtitlesDialog } from '../dialogs/subtitles-dialog/subtitles-dialog';
import { EditMetadataDialog } from '../dialogs/edit-metadata-dialog/edit-metadata-dialog';
import { IdentifyDialog } from '../dialogs/identify-dialog/identify-dialog';

type ItemAction = 'edit' | 'identify' | 'refresh' | 'images' | 'remove-image' | 'subtitles';

const WATCHED_COMMIT_DELAY_MS = 1500;

interface PendingWatchedChange {
    target: ItemActionTarget;
    watched: boolean;
    timeout: ReturnType<typeof setTimeout>;
}

@Component({
    selector: 'streamhog-item-actions',
    imports: [LucideCheck, ActionMenu],
    templateUrl: './item-actions.html',
    styleUrl: './item-actions.scss',
})
export class ItemActions {
    private itemActionsService = inject(ItemActionsService);
    private modalService = inject(ModalService);
    private authProvider = inject(AuthProvider);

    target = input.required<ItemActionTarget>();
    watched = input(false);

    watchedChange = output<boolean>();

    protected readonly commitDelayMs = WATCHED_COMMIT_DELAY_MS;

    pending = signal(false);
    watchedState = linkedSignal({
        source: () => ({ watched: this.watched(), key: this.targetKey() }),
        computation: source => source.watched,
    });
    private pendingChange?: PendingWatchedChange;

    private readonly targetKey = computed(() => targetKey(this.target()));

    canMarkWatched = computed(() => canMarkWatched(this.target()));
    private readonly canEditMetadata = computed(() => this.target().type === 'LIBRARY'
        ? this.authProvider.isAdmin()
        : this.authProvider.hasPermission('EDIT_METADATA'));
    private readonly canManageSubtitles = computed(() =>
        supportsSubtitles(this.target()) && this.authProvider.hasPermission('MANAGE_SUBTITLES'));

    private readonly metadataItems = computed<ActionMenuItem<ItemAction>[]>(() => [
        ...(supportsMetadataEdit(this.target()) ? [{ value: 'edit' as const, label: 'Edit metadata' }] : []),
        ...(supportsIdentify(this.target()) ? [{ value: 'identify' as const, label: 'Identify' }] : []),
        { value: 'refresh', label: 'Refresh metadata' },
        { value: 'images', label: allowedImageTypes(this.target()).length > 1 ? 'Change images' : 'Change image' },
        ...(this.target().customImage ? [{ value: 'remove-image' as const, label: 'Remove custom image' }] : []),
    ]);

    menuItems = computed<ActionMenuItem<ItemAction>[]>(() => [
        ...(this.canEditMetadata() ? this.metadataItems() : []),
        ...(this.canManageSubtitles() ? [{ value: 'subtitles' as const, label: 'Manage subtitles' }] : []),
    ]);

    constructor() {
        effect(() => {
            this.targetKey();
            untracked(() => this.commitWatched());
        });
        inject(DestroyRef).onDestroy(() => this.commitWatched());
    }

    toggleWatched(event: Event) {
        event.preventDefault();
        event.stopPropagation();

        const watched = !this.watchedState();
        this.setWatchedState(watched);

        if (this.pendingChange) {
            this.clearPending();
        } else {
            this.pendingChange = {
                target: this.target(),
                watched,
                timeout: setTimeout(() => this.commitWatched(), WATCHED_COMMIT_DELAY_MS),
            };
            this.pending.set(true);
        }
    }

    onAction(action: ItemAction) {
        const target = this.target();
        switch (action) {
            case 'edit':
                this.modalService.open(EditMetadataDialog, { target });
                break;
            case 'identify':
                this.modalService.open(IdentifyDialog, { target });
                break;
            case 'refresh':
                this.modalService.open(RefreshMetadataDialog, { target });
                break;
            case 'images':
                this.modalService.open(ChangeImagesDialog, { target });
                break;
            case 'subtitles':
                this.modalService.open(SubtitlesDialog, { target });
                break;
            case 'remove-image':
                this.itemActionsService.removeImage(target, allowedImageTypes(target)[0]).subscribe();
                break;
        }
    }

    private commitWatched() {
        const change = this.pendingChange;
        if (!change) {
            return;
        }

        this.clearPending();
        this.itemActionsService.setWatched(change.target, change.watched).subscribe({
            error: () => {
                if (targetKey(change.target) === untracked(this.targetKey)) {
                    this.setWatchedState(!change.watched);
                }
            },
        });
    }

    private setWatchedState(watched: boolean) {
        this.watchedState.set(watched);
        this.watchedChange.emit(watched);
    }

    private clearPending() {
        if (this.pendingChange) {
            clearTimeout(this.pendingChange.timeout);
            this.pendingChange = undefined;
        }
        this.pending.set(false);
    }
}
