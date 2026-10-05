import { Component, computed, effect, input, output, signal } from '@angular/core';
import { LucideArrowDown, LucideArrowUp, LucideRotateCcw, LucideX } from '@lucide/angular';
import { SettingOptionResponse, SettingResponse, SettingsGroupResponse, SettingUpdateRequest } from '../../../../api';
import { Select } from '../../../shared/select/select';
import { Loading } from '../../../shared/loading/loading';

@Component({
    selector: 'streamhog-settings-form',
    imports: [Select, Loading, LucideRotateCcw, LucideX, LucideArrowUp, LucideArrowDown],
    templateUrl: './settings-form.html',
    styleUrls: ['./settings-form.scss', '../../../shared/dialogs/dialogs.scss'],
    host: { '[class.dirty]': 'showSaveBar() && dirty()' },
})
export class SettingsForm {
    groups = input.required<SettingsGroupResponse[]>();
    saving = input(false);
    showHeadings = input(true);
    showSaveBar = input(true);

    save = output<SettingUpdateRequest[]>();
    draftChange = output<Record<string, string>>();

    private readonly draft = signal<Record<string, string | null>>({});

    dirty = computed(() => Object.keys(this.draft()).length > 0);

    values = computed(() => {
        const draft = this.draft();
        return Object.fromEntries(this.groups().flatMap(group => group.settings).map(setting => {
            const value = setting.key in draft ? draft[setting.key] ?? setting.defaultValue : setting.value;
            return [setting.key, value];
        }));
    });

    constructor() {
        effect(() => {
            this.groups();
            this.draft.set({});
        });
        effect(() => this.draftChange.emit(this.values()));
    }

    value(setting: SettingResponse): string {
        return this.values()[setting.key];
    }

    isChanged(setting: SettingResponse): boolean {
        return setting.key in this.draft();
    }

    canReset(setting: SettingResponse): boolean {
        const draft = this.draft();
        return setting.key in draft ? draft[setting.key] !== null : !setting.isDefault;
    }

    set(setting: SettingResponse, value: string) {
        this.draft.update(draft => {
            const { [setting.key]: _, ...rest } = draft;
            return value === setting.value && setting.type !== 'PASSWORD' ? rest : { ...rest, [setting.key]: value };
        });
    }

    reset(setting: SettingResponse) {
        this.draft.update(draft => {
            const { [setting.key]: _, ...rest } = draft;
            return setting.isDefault ? rest : { ...rest, [setting.key]: null };
        });
    }

    discard() {
        this.draft.set({});
    }

    submit() {
        this.save.emit(Object.entries(this.draft()).map(([key, value]) => ({ key, value: value ?? undefined })));
    }

    enumOption(setting: SettingResponse): SettingOptionResponse | undefined {
        return setting.options.find(option => option.value === this.value(setting));
    }

    list(setting: SettingResponse): string[] {
        try {
            return JSON.parse(this.value(setting));
        } catch {
            return [];
        }
    }

    addListItem(setting: SettingResponse, input: HTMLInputElement) {
        const items = input.value.trim().split(/\s+/).filter(it => it.length > 0);
        if (items.length > 0) {
            this.set(setting, JSON.stringify([...this.list(setting), ...items]));
        }
        input.value = '';
    }

    removeListItem(setting: SettingResponse, index: number) {
        this.set(setting, JSON.stringify(this.list(setting).filter((_, i) => i !== index)));
    }

    optionLabel(setting: SettingResponse, value: string): string {
        return setting.options.find(option => option.value === value)?.label ?? value;
    }

    move(setting: SettingResponse, index: number, offset: -1 | 1) {
        const order = [...this.list(setting)];
        const target = index + offset;
        if (target >= 0 && target < order.length) {
            [order[index], order[target]] = [order[target], order[index]];
            this.set(setting, JSON.stringify(order));
        }
    }
}
