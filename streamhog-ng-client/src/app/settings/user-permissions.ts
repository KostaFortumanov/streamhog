import { UserPermission } from '../../api';

export interface PermissionOption {
    value: UserPermission;
    label: string;
    description: string;
}

export const PERMISSION_OPTIONS: PermissionOption[] = [
    {
        value: 'MANAGE_SUBTITLES',
        label: 'Manage subtitles',
        description: 'Search, download, upload and delete subtitles.',
    },
    {
        value: 'EDIT_METADATA',
        label: 'Edit metadata',
        description: 'Edit, identify and refresh movies and TV shows, and change their images.',
    },
];
