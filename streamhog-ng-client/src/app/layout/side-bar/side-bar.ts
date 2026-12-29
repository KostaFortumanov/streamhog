import { Component, computed, inject, input, output } from '@angular/core';
import {
    LucideArrowLeftToLine,
    LucideArrowRightToLine,
    LucideClapperboard,
    LucideHouse,
    LucideLayoutDashboard,
    LucideSettings,
    LucideTv,
} from '@lucide/angular';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { NgOptimizedImage } from '@angular/common';
import { QuicklinkDirective } from 'ngx-quicklink';
import { LibraryService } from '../../../api';
import { AuthProvider } from '../../service/auth-provider';
import { rxResource } from '@angular/core/rxjs-interop';
import { reloadOnItemActions } from '../../shared/item-actions/reload-on-item-actions';

@Component({
    selector: 'streamhog-side-bar',
    imports: [
        LucideHouse,
        LucideClapperboard,
        RouterLink,
        QuicklinkDirective,
        RouterLinkActive,
        LucideTv,
        LucideLayoutDashboard,
        LucideSettings,
        LucideArrowLeftToLine,
        NgOptimizedImage,
        LucideArrowRightToLine,
    ],
    templateUrl: './side-bar.html',
    styleUrl: './side-bar.scss',
})
export class SideBar {
    libraryService = inject(LibraryService);
    isAdmin = inject(AuthProvider).isAdmin;

    isOpen = input<boolean>(true);

    toggle = output();
    closeMobile = output();

    private librariesResource = rxResource({ stream: () => this.libraryService.findAll() });
    libraries = computed(() => this.librariesResource.value() ?? []);

    constructor() {
        reloadOnItemActions(this.librariesResource);
    }
}
