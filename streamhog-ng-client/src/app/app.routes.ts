import { Routes } from '@angular/router';
import { MainNavigation } from './layout/main-navigation/main-navigation';
import { basicAuthGuard } from './guards/basic-auth.guard';
import { notAuthenticatedGuard } from './guards/not-authenticated.guard';
import { serverUnavailableGuard } from './guards/server-unavailable.guard';
import { adminGuard } from './guards/admin.guard';
import { setupRequiredGuard } from './guards/setup-required.guard';
import { setupGuard } from './guards/setup.guard';

export const routes: Routes = [{
    path: '',
    canActivate: [setupRequiredGuard, basicAuthGuard],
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
    }, {
        path: 'dashboard',
        canActivate: [adminGuard],
        loadComponent: () => import('./dashboard/dashboard').then(m => m.Dashboard),
        children: [{
            path: '',
            pathMatch: 'full',
            redirectTo: 'overview',
        }, {
            path: 'overview',
            loadComponent: () => import('./dashboard/pages/overview/overview').then(m => m.DashboardOverview),
        }, {
            path: 'activity',
            loadComponent: () => import('./dashboard/pages/activity/activity').then(m => m.DashboardActivity),
        }],
    }, {
        path: 'settings',
        canActivate: [adminGuard],
        loadComponent: () => import('./settings/pages/admin-settings/admin-settings').then(m => m.AdminSettings),
        children: [{
            path: '',
            pathMatch: 'full',
            redirectTo: 'libraries',
        }, {
            path: 'libraries',
            loadComponent: () => import('./settings/pages/libraries/libraries').then(m => m.LibrariesSettings),
        }, {
            path: 'users',
            loadComponent: () => import('./settings/pages/users/users').then(m => m.UsersSettings),
        }, {
            path: 'tasks',
            loadComponent: () => import('./settings/pages/tasks/tasks').then(m => m.TasksSettings),
        }, {
            path: ':group',
            loadComponent: () => import('./settings/pages/server-settings-group/server-settings-group').then(m => m.ServerSettingsGroup),
        }],
    }, {
        path: 'me/settings',
        loadComponent: () => import('./settings/pages/user-settings/user-settings').then(m => m.UserSettings),
        children: [{
            path: '',
            pathMatch: 'full',
            redirectTo: 'home',
        }, {
            path: 'libraries',
            loadComponent: () => import('./settings/pages/user-libraries/user-libraries').then(m => m.UserLibraries),
        }, {
            path: 'password',
            loadComponent: () => import('./settings/pages/user-password/user-password').then(m => m.UserPassword),
        }, {
            path: ':group',
            loadComponent: () => import('./settings/pages/user-settings-group/user-settings-group').then(m => m.UserSettingsGroup),
        }],
    }],
}, {
    path: 'video/:id',
    canActivate: [setupRequiredGuard, basicAuthGuard],
    loadComponent: () => import('./video-library/pages/video-player/video-player').then(m => m.VideoPlayer),
}, {
    path: 'login',
    canActivate: [setupRequiredGuard, notAuthenticatedGuard],
    loadComponent: () => import('./login/login').then(m => m.Login),
}, {
    path: 'setup',
    canActivate: [setupGuard],
    loadComponent: () => import('./setup/setup').then(m => m.Setup),
}, {
    path: 'unavailable',
    canActivate: [serverUnavailableGuard],
    loadComponent: () => import('./unavailable/unavailable').then(m => m.Unavailable),
}, {
    path: '**',
    redirectTo: '',
}];
