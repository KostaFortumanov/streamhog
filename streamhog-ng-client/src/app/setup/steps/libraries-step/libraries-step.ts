import { Component, computed, inject, output, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import {
    LucideArrowLeft,
    LucideCheck,
    LucideClapperboard,
    LucidePencil,
    LucidePlus,
    LucideTrash2,
    LucideTv,
} from '@lucide/angular';
import { AdminLibrariesService, LibrarySettingsResponse } from '../../../../api';
import { LibraryForm } from '../../../settings/components/library-form/library-form';
import { LibraryDialog } from '../../../settings/dialogs/library-dialog/library-dialog';
import { SetupProvider } from '../../../service/setup-provider';
import { ModalService } from '../../../shared/modal/modal.service';
import { Loading } from '../../../shared/loading/loading';
import { ToastService } from '../../../layout/toasts/toast.service';
import { errorMessage } from '../../../settings/error-message';

@Component({
    selector: 'streamhog-libraries-step',
    imports: [
        LibraryForm,
        Loading,
        LucideArrowLeft,
        LucideCheck,
        LucideClapperboard,
        LucidePencil,
        LucidePlus,
        LucideTrash2,
        LucideTv,
    ],
    templateUrl: './libraries-step.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', '../step.scss', './libraries-step.scss'],
})
export class LibrariesStep {
    private adminLibrariesService = inject(AdminLibrariesService);
    private setupProvider = inject(SetupProvider);
    private modalService = inject(ModalService);
    private toastService = inject(ToastService);
    private router = inject(Router);
    readonly form = viewChild(LibraryForm);

    back = output<void>();

    libraries = rxResource({ stream: () => this.adminLibrariesService.findLibraries() });
    adding = signal(false);
    finishing = signal(false);
    removing = signal<LibrarySettingsResponse['id'] | undefined>(undefined);

    readonly hasLibraries = computed(() => (this.libraries.value()?.length ?? 0) > 0);
    readonly busy = computed(() =>
        this.finishing() || this.removing() !== undefined || this.libraries.isLoading() || !!this.form()?.submitting());
    readonly showForm = computed(() => this.adding() || (this.libraries.hasValue() && !this.hasLibraries()));

    added(library: LibrarySettingsResponse) {
        this.toastService.success(`Added ${library.title}`);
        this.adding.set(false);
        this.form()?.reset();
        this.libraries.reload();
    }

    edit(library: LibrarySettingsResponse) {
        const ref = this.modalService.open(LibraryDialog, { library });
        ref.instance.saved.subscribe(() => this.libraries.reload());
    }

    remove(library: LibrarySettingsResponse) {
        this.removing.set(library.id);
        this.adminLibrariesService.deleteLibrary(library.id).subscribe({
            next: () => {
                this.removing.set(undefined);
                this.libraries.reload();
            },
            error: (error: HttpErrorResponse) => {
                this.removing.set(undefined);
                this.toastService.error(errorMessage(error, 'Failed removing library'));
            },
        });
    }

    finish() {
        this.finishing.set(true);
        this.setupProvider.complete().subscribe({
            next: () => {
                this.toastService.success(this.hasLibraries() ? 'Setup complete, scanning libraries' : 'Setup complete');
                void this.router.navigateByUrl('/');
            },
            error: (error: HttpErrorResponse) => {
                this.finishing.set(false);
                this.toastService.error(errorMessage(error, 'Failed completing setup'));
            },
        });
    }
}
