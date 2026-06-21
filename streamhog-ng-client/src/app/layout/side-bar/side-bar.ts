import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import {
    LucideArrowLeftToLine,
    LucideArrowRightToLine,
    LucideClapperboard,
    LucideHouse,
    LucideSettings,
    LucideTv,
} from '@lucide/angular';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { NgOptimizedImage } from '@angular/common';
import { QuicklinkDirective } from 'ngx-quicklink';
import { LibraryService } from '../../../api';
import { toSignal } from '@angular/core/rxjs-interop';

@Component({
    selector: 'streamhog-side-bar',
    imports: [
        LucideHouse,
        LucideClapperboard,
        RouterLink,
        QuicklinkDirective,
        RouterLinkActive,
        LucideTv,
        LucideSettings,
        LucideArrowLeftToLine,
        NgOptimizedImage,
        LucideArrowRightToLine,
    ],
    templateUrl: './side-bar.html',
    styleUrl: './side-bar.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SideBar {
    libraryService = inject(LibraryService);

    isOpen = input<boolean>(true);

    toggle = output();
    closeMobile = output();

    libraries = toSignal(this.libraryService.findAll(), { initialValue: [] });
}
