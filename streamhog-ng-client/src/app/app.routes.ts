import { Routes } from '@angular/router';
import { MainNavigation } from './layout/main-navigation/main-navigation';

export const routes: Routes = [{
    path: '',
    component: MainNavigation,
    children: [{
        path: '',
        loadComponent: () => import('./home/home').then(m => m.Home),
    }, {
        path: 'library/:slug',
        loadComponent: () => import('./library/library').then(m => m.Library),
    }],
}, {
    path: 'login',
    loadComponent: () => import('./login/login').then(m => m.Login),
}, {
    path: '**',
    redirectTo: '',
}];
