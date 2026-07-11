import { Component, signal } from '@angular/core';
import { NavBar } from '../nav-bar/nav-bar';
import { SideBar } from '../side-bar/side-bar';
import { RouterOutlet } from '@angular/router';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { RestoreScrollDirective } from '../../shared/directives/restore-scroll.directive';

@Component({
    selector: 'streamhog-main-navigation',
    imports: [
        NavBar,
        SideBar,
        RouterOutlet,
        CdkScrollable,
        RestoreScrollDirective,
    ],
    templateUrl: './main-navigation.html',
    styleUrl: './main-navigation.scss',
    hostDirectives: [RestoreScrollDirective],
})
export class MainNavigation {

    sidebarOpen = signal(true);
    sidebarMobileOpen = signal(false);

    toggleSidebar() {
        this.sidebarOpen.update(open => !open);
    }

    toggleMobileSidebar() {
        this.sidebarMobileOpen.update(open => !open);
    }
}
