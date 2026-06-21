import { Routes } from '@angular/router';
import { MainNavigation } from './layout/main-navigation/main-navigation';
import { basicAuthGuard } from './guards/basic-auth.guard';
import { notAuthenticatedGuard } from './guards/not-authenticated.guard';

export const routes: Routes = [{
    path: '',
    canActivate: [basicAuthGuard],
    component: MainNavigation,
    children: [{
        path: '',
        loadComponent: () => import('./home/home').then(m => m.Home),
    }, {
        path: 'library/:slug',
        loadComponent: () => import('./video-library/pages/library/library').then(m => m.Library),
    }],
}, {
    path: 'video/:id',
    loadComponent: () => import('./video-library/pages/video-player/video-player').then(m => m.VideoPlayerComponent),
}, {
    path: 'login',
    canActivate: [notAuthenticatedGuard],
    loadComponent: () => import('./login/login').then(m => m.Login),
}, {
    path: '**',
    redirectTo: '',
}];
