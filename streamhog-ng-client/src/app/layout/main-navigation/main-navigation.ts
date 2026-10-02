import { Component, signal } from '@angular/core';
import { NavBar } from '../nav-bar/nav-bar';
import { SideBar } from '../side-bar/side-bar';
import { RouterOutlet } from '@angular/router';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { RestoreScrollDirective } from '../../shared/directives/restore-scroll.directive';

const SIDEBAR_COLLAPSED_KEY = 'streamhog.sidebarCollapsed';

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
    hostDirectives: [RestoreScrollDirective, CdkScrollable],
})
export class MainNavigation {

    sidebarOpen = signal(!readSidebarCollapsed());
    sidebarMobileOpen = signal(false);

    toggleSidebar() {
        this.sidebarOpen.update(open => !open);
        writeSidebarCollapsed(!this.sidebarOpen());
    }

    toggleMobileSidebar() {
        this.sidebarMobileOpen.update(open => !open);
    }
}

function readSidebarCollapsed(): boolean {
    try {
        return localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === 'true';
    } catch {
        return false;
    }
}

function writeSidebarCollapsed(collapsed: boolean) {
    try {
        localStorage.setItem(SIDEBAR_COLLAPSED_KEY, String(collapsed));
    } catch {
    }
}
