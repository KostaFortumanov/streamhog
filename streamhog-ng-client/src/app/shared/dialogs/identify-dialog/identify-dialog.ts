import { Component, computed, inject, input, linkedSignal, output, signal, viewChild } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { rxResource } from '@angular/core/rxjs-interop';
import { Listbox, Option } from '@angular/aria/listbox';
import { LucideSearch } from '@lucide/angular';
import { Modal } from '../../modal/modal';
import { ModalComponent } from '../../modal/modal.service';
import { Loading } from '../../loading/loading';
import { ItemActionsService } from '../../item-actions/item-actions.service';
import { IdentifySearch, ItemActionTarget } from '../../item-actions/item-action-target';
import { IdentifyCandidateResponse } from '../../../../api';
import { errorMessage } from '../../../settings/error-message';

@Component({
    selector: 'streamhog-identify-dialog',
    imports: [Modal, Listbox, Option, NgOptimizedImage, LucideSearch, Loading],
    templateUrl: './identify-dialog.html',
    styleUrl: './identify-dialog.scss',
})
export class IdentifyDialog implements ModalComponent {
    private itemActionsService = inject(ItemActionsService);
    private readonly modal = viewChild.required(Modal);

    target = input.required<ItemActionTarget>();
    closed = output<void>();

    private metadata = rxResource({
        params: () => this.target(),
        stream: ({ params }) => this.itemActionsService.findMetadata(params),
    });

    title = linkedSignal(() => this.metadata.value()?.title ?? '');
    year = linkedSignal(() => this.metadata.value()?.releaseDate?.slice(0, 4) ?? '');
    tmdbId = signal('');
    imdbId = signal('');

    private searchRequest = signal<IdentifySearch | null>(null);

    candidates = rxResource({
        params: () => {
            const request = this.searchRequest();
            return request ? { target: this.target(), request } : undefined;
        },
        stream: ({ params }) => this.itemActionsService.findIdentifyCandidates(params.target, params.request),
    });

    candidatesError = computed(() => {
        const error = this.candidates.error();
        return error instanceof HttpErrorResponse
            ? errorMessage(error, 'Failed searching metadata providers.')
            : error ? 'Failed searching metadata providers.' : null;
    });

    selectedKey = linkedSignal<IdentifyCandidateResponse[] | undefined, string | null>({
        source: () => this.candidates.value(),
        computation: candidates => candidates?.length === 1 ? candidateKey(candidates[0]) : null,
    });

    selectedValues = computed(() => {
        const key = this.selectedKey();
        return key ? [key] : [];
    });

    canSearch = computed(() =>
        [this.title(), this.tmdbId(), this.imdbId()].some(value => value.trim().length > 0));

    saving = signal(false);

    canSave = computed(() => !this.saving() && this.selectedCandidate() != null);

    protected readonly candidateKey = candidateKey;

    search(event: Event) {
        event.preventDefault();
        if (!this.canSearch()) {
            return;
        }

        const year = Number.parseInt(this.year().trim(), 10);
        this.searchRequest.set({
            title: this.title().trim(),
            year: Number.isNaN(year) ? undefined : year,
            tmdbId: this.tmdbId().trim(),
            imdbId: this.imdbId().trim(),
        });
    }

    onCandidateChange(values: string[]) {
        this.selectedKey.set(values[values.length - 1] ?? null);
    }

    save() {
        const candidate = this.selectedCandidate();
        if (!candidate) {
            return;
        }

        this.saving.set(true);
        this.itemActionsService.identify(this.target(), candidate).subscribe({
            next: () => this.modal().close(),
            error: () => this.saving.set(false),
        });
    }

    cancel() {
        this.modal().close();
    }

    private selectedCandidate(): IdentifyCandidateResponse | null {
        const key = this.selectedKey();
        return this.candidates.value()?.find(candidate => candidateKey(candidate) === key) ?? null;
    }
}

function candidateKey(candidate: IdentifyCandidateResponse): string {
    return candidate.tmdbId ? `tmdb:${candidate.tmdbId}` : `imdb:${candidate.imdbId}`;
}
