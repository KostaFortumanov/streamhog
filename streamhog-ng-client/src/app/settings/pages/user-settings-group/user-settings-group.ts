import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { SettingsForm } from '../../components/settings-form/settings-form';
import { UserSettingsStore } from '../../store/user-settings-store';
import { subtitleStyleProperties, SubtitleStyleSettings } from '../../../service/subtitle-style';

@Component({
    selector: 'streamhog-user-settings-group',
    imports: [SettingsForm],
    templateUrl: './user-settings-group.html',
    styleUrl: './user-settings-group.scss',
})
export class UserSettingsGroup {
    private route = inject(ActivatedRoute);
    store = inject(UserSettingsStore);

    groupName = toSignal(this.route.params.pipe(map(params => params['group'] as string)));
    groups = computed(() => {
        const group = this.store.findGroup(this.groupName());
        return group ? [group] : undefined;
    });

    private readonly values = signal<Record<string, string>>({});

    subtitleStyle = computed(() => {
        const values = this.values();
        if (!values['subtitles.font_size']) {
            return {};
        }
        return subtitleStyleProperties({
            subtitleFontSize: values['subtitles.font_size'],
            subtitleTextColor: values['subtitles.text_color'],
            subtitleBackgroundColor: values['subtitles.background_color'],
            subtitleBackgroundOpacity: Number(values['subtitles.background_opacity']) || 0,
            subtitleEdgeStyle: values['subtitles.edge_style'],
        } as SubtitleStyleSettings);
    });

    onDraftChange(values: Record<string, string>) {
        this.values.set(values);
    }
}
