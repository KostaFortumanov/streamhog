import { inject, Injectable, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { ActionsService, AdminActionsService, ImageCandidateResponse } from '../../../api';
import { ToastService } from '../../layout/toasts/toast.service';
import { apiActionTarget, ImageType, ItemActionTarget } from './item-action-target';

@Injectable({ providedIn: 'root' })
export class ItemActionsService {
    private actionsService = inject(ActionsService);
    private adminActionsService = inject(AdminActionsService);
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

    private onImageChanged() {
        this.toastService.success('Image changed');
        this.notifyChanged();
    }

    private notifyChanged() {
        this._version.update(version => version + 1);
    }
}
