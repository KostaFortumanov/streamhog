import { inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import {
    ActionsService,
    AdminActionsService,
    AdminSubtitlesService,
    ExternalSubtitleResponse,
    IdentifyCandidateResponse,
    ImageCandidateResponse,
    ImageType,
    ItemMetadataRequest,
    ItemMetadataResponse,
    SubtitleCandidateResponse,
    SubtitleLanguagesResponse,
} from '../../../api';
import { ToastService } from '../../layout/toasts/toast.service';
import { errorMessage } from '../../settings/error-message';
import { apiActionTarget, IdentifySearch, ItemActionTarget } from './item-action-target';

@Injectable({ providedIn: 'root' })
export class ItemActionsService {
    private actionsService = inject(ActionsService);
    private adminActionsService = inject(AdminActionsService);
    private adminSubtitlesService = inject(AdminSubtitlesService);
    private toastService = inject(ToastService);

    private readonly _version = signal(0);

    readonly version = this._version.asReadonly();

    setWatched(target: ItemActionTarget, watched: boolean): Observable<unknown> {
        return this.actionsService.setWatched(apiActionTarget(target), target.id, { watched }).pipe(
            tap({
                next: () => this.notifyChanged(),
                error: () => this.toastService.error(`Failed marking as ${watched ? 'watched' : 'unwatched'}`),
            }),
        );
    }

    refresh(target: ItemActionTarget, replaceMetadata: boolean, replaceImages: boolean): Observable<unknown> {
        return this.adminActionsService.refresh(apiActionTarget(target), target.id, {
            replaceMetadata,
            replaceImages,
        }).pipe(
            tap({
                next: () => this.toastService.success('Refresh started, changes will appear shortly'),
                error: () => this.toastService.error('Failed starting refresh'),
            }),
        );
    }

    findMetadata(target: ItemActionTarget): Observable<ItemMetadataResponse> {
        return this.adminActionsService.findMetadata(apiActionTarget(target), target.id).pipe(
            tap({ error: () => this.toastService.error('Failed loading metadata') }),
        );
    }

    updateMetadata(target: ItemActionTarget, request: ItemMetadataRequest): Observable<unknown> {
        return this.adminActionsService.updateMetadata(apiActionTarget(target), target.id, request).pipe(
            tap({
                next: () => this.notifyChanged(),
                error: error => this.toastService.error(errorMessage(error, 'Failed saving metadata')),
            }),
        );
    }

    findIdentifyCandidates(target: ItemActionTarget, search: IdentifySearch): Observable<IdentifyCandidateResponse[]> {
        return this.adminActionsService.findIdentifyCandidates(
            apiActionTarget(target),
            target.id,
            search.title || undefined,
            search.year,
            search.tmdbId || undefined,
            search.imdbId || undefined,
        );
    }

    identify(target: ItemActionTarget, candidate: IdentifyCandidateResponse): Observable<unknown> {
        return this.adminActionsService.identify(apiActionTarget(target), target.id, {
            tmdbId: candidate.tmdbId,
            imdbId: candidate.imdbId,
        }).pipe(
            tap({
                next: () => this.toastService.success('Identified, metadata will update shortly'),
                error: error => this.toastService.error(errorMessage(error, 'Failed identifying')),
            }),
        );
    }

    findImageCandidates(target: ItemActionTarget, type: ImageType): Observable<ImageCandidateResponse[]> {
        return this.adminActionsService.findImageCandidates(apiActionTarget(target), target.id, type);
    }

    setImage(target: ItemActionTarget, type: ImageType, url: string): Observable<unknown> {
        return this.adminActionsService.setImage(apiActionTarget(target), target.id, type, { url }).pipe(
            tap({
                next: () => this.onImageChanged(),
                error: () => this.toastService.error('Failed changing image'),
            }),
        );
    }

    uploadImage(target: ItemActionTarget, type: ImageType, file: File): Observable<unknown> {
        return this.adminActionsService.uploadImage(apiActionTarget(target), target.id, type, file).pipe(
            tap({
                next: () => this.onImageChanged(),
                error: () => this.toastService.error('Failed uploading image'),
            }),
        );
    }

    removeImage(target: ItemActionTarget, type: ImageType): Observable<unknown> {
        return this.adminActionsService.removeImage(apiActionTarget(target), target.id, type).pipe(
            tap({
                next: () => {
                    this.toastService.success('Custom image removed');
                    this.notifyChanged();
                },
                error: () => this.toastService.error('Failed removing image'),
            }),
        );
    }

    findSubtitleLanguages(): Observable<SubtitleLanguagesResponse> {
        return this.adminSubtitlesService.findSubtitleLanguages();
    }

    findExternalSubtitles(target: ItemActionTarget): Observable<ExternalSubtitleResponse[]> {
        return this.adminSubtitlesService.findExternalSubtitles(target.id);
    }

    searchSubtitles(target: ItemActionTarget, language: string, query: string): Observable<SubtitleCandidateResponse[]> {
        return this.adminSubtitlesService.searchSubtitles(target.id, [language], query || undefined);
    }

    downloadSubtitle(target: ItemActionTarget, candidate: SubtitleCandidateResponse): Observable<unknown> {
        return this.adminSubtitlesService.downloadSubtitle(target.id, {
            source: candidate.source,
            fileId: candidate.fileId,
            language: candidate.language,
            forced: candidate.forced,
            hearingImpaired: candidate.hearingImpaired,
        }).pipe(
            tap({
                next: () => this.onSubtitlesChanged('Subtitle downloaded'),
                error: error => this.toastService.error(errorMessage(error, 'Failed downloading subtitle')),
            }),
        );
    }

    uploadSubtitle(
        target: ItemActionTarget,
        file: File,
        language: string,
        forced: boolean,
        hearingImpaired: boolean,
    ): Observable<unknown> {
        return this.adminSubtitlesService.uploadSubtitle(target.id, file, language || undefined, forced, hearingImpaired).pipe(
            tap({
                next: () => this.onSubtitlesChanged('Subtitle uploaded'),
                error: error => this.toastService.error(errorMessage(error, 'Failed uploading subtitle')),
            }),
        );
    }

    deleteSubtitle(target: ItemActionTarget, subtitleId: number): Observable<unknown> {
        return this.adminSubtitlesService.deleteSubtitle(target.id, subtitleId).pipe(
            tap({
                next: () => this.onSubtitlesChanged('Subtitle removed'),
                error: () => this.toastService.error('Failed removing subtitle'),
            }),
        );
    }

    private onSubtitlesChanged(message: string) {
        this.toastService.success(message);
        this.notifyChanged();
    }

    private onImageChanged() {
        this.toastService.success('Image changed');
        this.notifyChanged();
    }

    notifyChanged() {
        this._version.update(version => version + 1);
    }
}
