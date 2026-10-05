import { Component, input, output, viewChild } from '@angular/core';
import { LibrarySettingsResponse } from '../../../../api';
import { Modal } from '../../../shared/modal/modal';
import { ModalComponent } from '../../../shared/modal/modal.service';
import { Loading } from '../../../shared/loading/loading';
import { LibraryForm } from '../../components/library-form/library-form';

@Component({
    selector: 'streamhog-library-dialog',
    imports: [Modal, Loading, LibraryForm],
    templateUrl: './library-dialog.html',
    styleUrls: ['../../../shared/dialogs/dialogs.scss'],
})
export class LibraryDialog implements ModalComponent {
    private readonly modal = viewChild.required(Modal);
    readonly form = viewChild.required(LibraryForm);

    library = input<LibrarySettingsResponse | undefined>(undefined);

    saved = output<LibrarySettingsResponse>();
    closed = output<void>();

    onSaved(library: LibrarySettingsResponse) {
        this.saved.emit(library);
        this.modal().close();
    }

    cancel() {
        this.modal().close();
    }
}
