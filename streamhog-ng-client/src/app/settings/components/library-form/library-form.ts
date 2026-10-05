import { Component, computed, inject, input, OnInit, output, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { LucideFolderPlus, LucideX } from '@lucide/angular';
import { AdminLibrariesService, LibraryRequest, LibrarySettingsResponse } from '../../../../api';
import { ModalService } from '../../../shared/modal/modal.service';
import { Select } from '../../../shared/select/select';
import { DirectoryBrowserDialog } from '../../dialogs/directory-browser-dialog/directory-browser-dialog';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../error-message';

interface TypeOption {
    value: LibraryRequest['type'];
    label: string;
}

const TYPE_OPTIONS: TypeOption[] = [
    { value: 'MOVIES', label: 'Movies' },
    { value: 'TV_SHOWS', label: 'TV shows' },
];

@Component({
    selector: 'streamhog-library-form',
    imports: [Select, LucideFolderPlus, LucideX],
    templateUrl: './library-form.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', './library-form.scss'],
})
export class LibraryForm implements OnInit {
    private adminLibrariesService = inject(AdminLibrariesService);
    private modalService = inject(ModalService);
    private toastService = inject(ToastService);

    library = input<LibrarySettingsResponse | undefined>(undefined);
    formId = input.required<string>();

    saved = output<LibrarySettingsResponse>();

    readonly typeOptions = TYPE_OPTIONS;

    title = signal('');
    type = signal<TypeOption>(TYPE_OPTIONS[0]);
    paths = signal<string[]>([]);
    submitting = signal(false);

    valid = computed(() => this.title().trim().length > 0 && this.paths().length > 0);

    ngOnInit() {
        const library = this.library();
        if (library) {
            this.title.set(library.title);
            this.type.set(TYPE_OPTIONS.find(it => it.value === library.type) ?? TYPE_OPTIONS[0]);
            this.paths.set([...library.paths]);
        }
    }

    browse() {
        const ref = this.modalService.open(DirectoryBrowserDialog, { initialPath: this.paths().at(-1) });
        ref.instance.selected.subscribe(path => {
            if (!this.paths().includes(path)) {
                this.paths.update(paths => [...paths, path]);
            }
        });
    }

    removePath(path: string) {
        this.paths.update(paths => paths.filter(it => it !== path));
    }

    reset() {
        this.title.set('');
        this.type.set(TYPE_OPTIONS[0]);
        this.paths.set([]);
    }

    submit() {
        const request: LibraryRequest = { title: this.title(), type: this.type().value, paths: this.paths() };
        const library = this.library();
        const save = library
            ? this.adminLibrariesService.updateLibrary(library.id, request)
            : this.adminLibrariesService.createLibrary(request);

        this.submitting.set(true);
        save.subscribe({
            next: saved => {
                this.submitting.set(false);
                this.saved.emit(saved);
            },
            error: (error: HttpErrorResponse) => {
                this.submitting.set(false);
                this.toastService.error(errorMessage(error, 'Failed saving library'));
            },
        });
    }
}
