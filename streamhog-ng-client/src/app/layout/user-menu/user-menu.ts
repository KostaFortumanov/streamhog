import { Component, inject, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { Menu, MenuItem, MenuTrigger } from '@angular/aria/menu';
import { ConnectedPosition, OverlayModule, ScrollStrategyOptions } from '@angular/cdk/overlay';
import { LucideCircleUserRound, LucideLogOut, LucideSettings } from '@lucide/angular';
import { AuthProvider } from '../../service/auth-provider';
import { ToastService } from '../toasts/toast.service';

type UserMenuAction = 'settings' | 'logout';

const POSITIONS: ConnectedPosition[] = [
    { originX: 'end', originY: 'bottom', overlayX: 'end', overlayY: 'top' },
];

@Component({
    selector: 'streamhog-user-menu',
    imports: [MenuTrigger, Menu, MenuItem, OverlayModule, LucideCircleUserRound, LucideSettings, LucideLogOut],
    templateUrl: './user-menu.html',
    styleUrls: ['../../shared/menu/action-menu.scss', './user-menu.scss'],
})
export class UserMenu {
    private router = inject(Router);
    private authProvider = inject(AuthProvider);
    private toastService = inject(ToastService);
    protected readonly menu = viewChild<Menu<UserMenuAction>>('menu');
    private readonly trigger = viewChild.required(MenuTrigger);

    protected readonly scrollStrategy = inject(ScrollStrategyOptions).close();
    protected readonly positions = POSITIONS;

    username = this.authProvider.username;

    onItemSelected(action: UserMenuAction) {
        this.trigger().close();
        switch (action) {
            case 'settings':
                this.router.navigate(['/me', 'settings']);
                break;
            case 'logout':
                this.authProvider.logout().subscribe({
                    next: () => this.router.navigate(['/login']),
                    error: () => this.toastService.error('Failed logging out'),
                });
                break;
        }
    }

    onOutsideClick(event: MouseEvent) {
        if (!this.trigger().element.contains(event.target as Node)) {
            this.trigger().close();
        }
    }
}
