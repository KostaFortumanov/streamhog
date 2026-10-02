import { Routes } from '@angular/router';
import { MainNavigation } from './layout/main-navigation/main-navigation';
import { basicAuthGuard } from './guards/basic-auth.guard';
import { notAuthenticatedGuard } from './guards/not-authenticated.guard';
import { serverUnavailableGuard } from './guards/server-unavailable.guard';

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
    }, {
        path: 'media/:id',
        loadComponent: () => import('./video-library/pages/media-details/media-details').then(m => m.MediaDetails),
    }, {
        path: 'tv_show/:id',
        loadComponent: () => import('./video-library/pages/tv-show-details/tv-show-details').then(m => m.TvShowDetails),
    }, {
        path: 'tv_show/:id/season/:seasonNumber',
        loadComponent: () => import('./video-library/pages/season-details/season-details').then(m => m.SeasonDetails),
    }, {
        path: 'person/:id',
        loadComponent: () => import('./video-library/pages/person-details/person-details').then(m => m.PersonDetails),
    }, {
        path: 'person/:id/tv_show/:tvShowId',
        loadComponent: () => import('./video-library/pages/person-tv-show-episodes/person-tv-show-episodes').then(m => m.PersonTvShowEpisodes),
    }],
}, {
    path: 'video/:id',
    canActivate: [basicAuthGuard],
    loadComponent: () => import('./video-library/pages/video-player/video-player').then(m => m.VideoPlayer),
}, {
    path: 'login',
    canActivate: [notAuthenticatedGuard],
    loadComponent: () => import('./login/login').then(m => m.Login),
}, {
    path: 'unavailable',
    canActivate: [serverUnavailableGuard],
    loadComponent: () => import('./unavailable/unavailable').then(m => m.Unavailable),
}, {
    path: '**',
    redirectTo: '',
}];
