import {
    afterRenderEffect,
    Component,
    computed,
    DestroyRef,
    inject,
    input,
    linkedSignal,
    output,
    signal,
    viewChild,
    viewChildren,
} from '@angular/core';
import { LowerCasePipe, NgOptimizedImage, NgTemplateOutlet, UpperCasePipe } from '@angular/common';
import { rxResource } from '@angular/core/rxjs-interop';
import { of } from 'rxjs';
import { Tab, TabContent, TabList, TabPanel, Tabs } from '@angular/aria/tabs';
import { Listbox, Option } from '@angular/aria/listbox';
import { LucideUpload } from '@lucide/angular';
import { Modal } from '../../modal/modal';
import { ModalComponent } from '../../modal/modal.service';
import { Loading } from '../../loading/loading';
import { ItemActionsService } from '../../item-actions/item-actions.service';
import { ImageType } from '../../../../api';
import {
    allowedImageTypes,
    IMAGE_TYPE_LABELS,
    ItemActionTarget,
    supportsExternalImages,
} from '../../item-actions/item-action-target';

interface UploadSelection {
    file: File;
    previewUrl: string;
}

@Component({
    selector: 'streamhog-change-images-dialog',
    imports: [
        Modal,
        Tabs,
        TabList,
        Tab,
        TabPanel,
        TabContent,
        Listbox,
        Option,
        NgTemplateOutlet,
        NgOptimizedImage,
        LowerCasePipe,
        UpperCasePipe,
        LucideUpload,
        Loading,
    ],
    templateUrl: './change-images-dialog.html',
    styleUrl: './change-images-dialog.scss',
})
export class ChangeImagesDialog implements ModalComponent {
    private itemActionsService = inject(ItemActionsService);
    private readonly modal = viewChild.required(Modal);
    private readonly tabPanels = viewChildren(TabPanel);

    target = input.required<ItemActionTarget>();
    closed = output<void>();

    protected readonly typeLabels = IMAGE_TYPE_LABELS;

    imageTypes = computed(() => allowedImageTypes(this.target()));
    externalImages = computed(() => supportsExternalImages(this.target()));
    heading = computed(() => this.imageTypes().length > 1 ? 'Change images' : `Change ${IMAGE_TYPE_LABELS[this.imageTypes()[0]].toLowerCase()}`);

    selectedType = linkedSignal<ImageType>(() => this.imageTypes()[0]);

    selectedUrl = linkedSignal<ImageType, string | null>({
        source: this.selectedType,
        computation: () => null,
    });

    upload = linkedSignal<ImageType, UploadSelection | null>({
        source: this.selectedType,
        computation: () => null,
    });

    saving = signal(false);

    candidates = rxResource({
        params: () => ({ target: this.target(), type: this.selectedType(), external: this.externalImages() }),
        stream: ({ params }) => params.external
            ? this.itemActionsService.findImageCandidates(params.target, params.type)
            : of([]),
    });

    selectedValues = computed(() => {
        const url = this.selectedUrl();
        return url ? [url] : [];
    });

    canSave = computed(() => !this.saving() && (this.selectedUrl() != null || this.upload() != null));

    constructor() {
        inject(DestroyRef).onDestroy(() => this.revokeUploadPreview());

        // ngTabPanel always makes the visible panel a tab stop, but the panel content is focusable itself
        afterRenderEffect({
            write: () => this.tabPanels()
                .filter(panel => panel.visible())
                .forEach(panel => panel.element.setAttribute('tabindex', '-1')),
        });
    }

    onTabChange(type: string | undefined) {
        if (type) {
            this.revokeUploadPreview();
            this.selectedType.set(type as ImageType);
        }
    }

    onCandidateChange(values: string[]) {
        this.selectedUrl.set(values[values.length - 1] ?? null);
        if (this.selectedUrl()) {
            this.revokeUploadPreview();
            this.upload.set(null);
        }
    }

    onFileSelected(event: Event) {
        const fileInput = event.target as HTMLInputElement;
        const file = fileInput.files?.[0];
        fileInput.value = '';
        if (!file) {
            return;
        }

        this.revokeUploadPreview();
        this.upload.set({ file, previewUrl: URL.createObjectURL(file) });
        this.selectedUrl.set(null);
    }

    save() {
        const type = this.selectedType();
        const upload = this.upload();
        const url = this.selectedUrl();
        const request = upload
            ? this.itemActionsService.uploadImage(this.target(), type, upload.file)
            : url
                ? this.itemActionsService.setImage(this.target(), type, url)
                : null;

        if (request) {
            this.saving.set(true);
            request.subscribe({
                next: () => this.modal().close(),
                error: () => this.saving.set(false),
            });
        }
    }

    cancel() {
        this.modal().close();
    }

    private revokeUploadPreview() {
        const upload = this.upload();
        if (upload) {
            URL.revokeObjectURL(upload.previewUrl);
        }
    }
}
