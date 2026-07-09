import { ChangeDetectionStrategy, Component, signal } from '@angular/core';
import { NavBar } from '../nav-bar/nav-bar';
import { SideBar } from '../side-bar/side-bar';
import { RouterOutlet } from '@angular/router';
import { CdkScrollable } from '@angular/cdk/scrolling';

@Component({
    selector: 'streamhog-main-navigation',
    imports: [
        NavBar,
        SideBar,
        RouterOutlet,
        CdkScrollable,
    ],
    templateUrl: './main-navigation.html',
    styleUrl: './main-navigation.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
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
