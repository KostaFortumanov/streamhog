import { Component, inject, input, output, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { LucideArrowUp, LucideFolder } from '@lucide/angular';
import { AdminLibrariesService } from '../../../../api';
import { Modal } from '../../../shared/modal/modal';
import { ModalComponent } from '../../../shared/modal/modal.service';
import { Loading } from '../../../shared/loading/loading';

@Component({
    selector: 'streamhog-directory-browser-dialog',
    imports: [Modal, Loading, LucideFolder, LucideArrowUp],
    templateUrl: './directory-browser-dialog.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss', './directory-browser-dialog.scss'],
})
export class DirectoryBrowserDialog implements ModalComponent {
    private adminLibrariesService = inject(AdminLibrariesService);
    private readonly modal = viewChild.required(Modal);

    initialPath = input<string | undefined>(undefined);

    selected = output<string>();
    closed = output<void>();

    path = signal<string | undefined>(undefined);

    listing = rxResource({
        params: () => ({ path: this.path() ?? this.initialPath() }),
        stream: ({ params }) => this.adminLibrariesService.listDirectories(params.path),
    });

    open(path: string | undefined) {
        this.path.set(path ?? '');
    }

    select() {
        const path = this.listing.value()?.path;
        if (path) {
            this.selected.emit(path);
            this.modal().close();
        }
    }

    cancel() {
        this.modal().close();
    }
}
