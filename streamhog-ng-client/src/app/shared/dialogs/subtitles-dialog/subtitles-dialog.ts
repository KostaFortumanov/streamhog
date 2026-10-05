import {
    afterRenderEffect,
    Component,
    computed,
    inject,
    input,
    linkedSignal,
    output,
    signal,
    viewChild,
    viewChildren,
} from '@angular/core';
import { DecimalPipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { rxResource } from '@angular/core/rxjs-interop';
import { of } from 'rxjs';
import { Tab, TabContent, TabList, TabPanel, Tabs } from '@angular/aria/tabs';
import { Listbox, Option } from '@angular/aria/listbox';
import { LucideSearch, LucideTrash2, LucideUpload } from '@lucide/angular';
import { Modal } from '../../modal/modal';
import { ModalComponent } from '../../modal/modal.service';
import { Loading } from '../../loading/loading';
import { Select } from '../../select/select';
import { ItemActionsService } from '../../item-actions/item-actions.service';
import { ItemActionTarget } from '../../item-actions/item-action-target';
import { SettingOptionResponse, SubtitleCandidateResponse, SubtitleLanguagesResponse } from '../../../../api';
import { errorMessage } from '../../../settings/error-message';

type SubtitlesTab = 'current' | 'search' | 'upload';

interface SearchRequest {
    language: string;
    query: string;
}

const DEFAULT_LANGUAGE = 'eng';
const UNKNOWN_LANGUAGE: SettingOptionResponse = { value: '', label: 'Unknown' };
const HEARING_IMPAIRED_TAGS = ['sdh', 'cc', 'hi'];
const FORCED_TAGS = ['forced', 'foreign'];

@Component({
    selector: 'streamhog-subtitles-dialog',
    imports: [
        Modal,
        Tabs,
        TabList,
        Tab,
        TabPanel,
        TabContent,
        Listbox,
        Option,
        DecimalPipe,
        NgTemplateOutlet,
        LucideSearch,
        LucideTrash2,
        LucideUpload,
        Loading,
        Select,
    ],
    templateUrl: './subtitles-dialog.html',
    styleUrls: ['../dialogs.scss', '../change-images-dialog/change-images-dialog.scss', './subtitles-dialog.scss'],
})
export class SubtitlesDialog implements ModalComponent {
    private itemActionsService = inject(ItemActionsService);
    private readonly modal = viewChild.required(Modal);
    private readonly tabPanels = viewChildren(TabPanel);

    target = input.required<ItemActionTarget>();
    closed = output<void>();

    readonly tabs: { value: SubtitlesTab; label: string }[] = [
        { value: 'search', label: 'Search' },
        { value: 'upload', label: 'Upload' },
        { value: 'current', label: 'Current' },
    ];

    selectedTab = signal<SubtitlesTab>('search');
    saving = signal(false);
    deleting = signal<number | null>(null);

    languages = rxResource({
        stream: () => this.itemActionsService.findSubtitleLanguages(),
    });

    loadedLanguages = computed(() => this.languages.hasValue() ? this.languages.value() : undefined);
    languageOptions = computed(() => this.loadedLanguages()?.languages ?? []);

    searchLanguage = linkedSignal<SettingOptionResponse | undefined>(() => {
        const languages = this.loadedLanguages();
        const preferred = languages?.preferredLanguage ?? DEFAULT_LANGUAGE;
        return languages?.languages.find(language => language.value === preferred);
    });
    searchQuery = signal('');
    searchRequest = linkedSignal<SubtitleLanguagesResponse | undefined, SearchRequest | null>({
        source: () => this.loadedLanguages(),
        computation: languages => languages
            ? { language: languages.preferredLanguage ?? DEFAULT_LANGUAGE, query: '' }
            : null,
    });

    candidates = rxResource({
        params: () => ({ target: this.target(), request: this.searchRequest() }),
        stream: ({ params }) => params.request
            ? this.itemActionsService.searchSubtitles(params.target, params.request.language, params.request.query)
            : of([]),
    });

    foundCandidates = computed(() => this.candidates.hasValue() ? this.candidates.value() : []);
    exactMatches = computed(() => this.foundCandidates().filter(candidate => candidate.hashMatch));
    otherMatches = computed(() => this.foundCandidates().filter(candidate => !candidate.hashMatch));

    candidatesError = computed(() => {
        const error = this.candidates.error();
        return error instanceof HttpErrorResponse
            ? errorMessage(error, 'Failed searching subtitles.')
            : error ? 'Failed searching subtitles.' : null;
    });

    selectedCandidate = linkedSignal<SubtitleCandidateResponse[], SubtitleCandidateResponse | null>({
        source: () => this.foundCandidates(),
        computation: () => null,
    });

    selectedCandidateValues = computed(() => {
        const candidate = this.selectedCandidate();
        return candidate ? [candidate.fileId] : [];
    });

    uploadLanguageOptions = computed(() => [UNKNOWN_LANGUAGE, ...this.languageOptions()]);
    uploadFile = signal<File | null>(null);
    uploadLanguage = signal<SettingOptionResponse>(UNKNOWN_LANGUAGE);
    uploadForced = signal(false);
    uploadHearingImpaired = signal(false);

    current = rxResource({
        params: () => ({ target: this.target() }),
        stream: ({ params }) => this.itemActionsService.findExternalSubtitles(params.target),
    });

    canSave = computed(() => {
        if (this.saving()) {
            return false;
        }
        switch (this.selectedTab()) {
            case 'search':
                return this.selectedCandidate() != null;
            case 'upload':
                return this.uploadFile() != null;
            case 'current':
                return false;
        }
    });

    saveLabel = computed(() => this.selectedTab() === 'upload' ? 'Upload' : 'Download');

    constructor() {
        afterRenderEffect({
            write: () => this.tabPanels()
                .filter(panel => panel.visible())
                .forEach(panel => panel.element.setAttribute('tabindex', '-1')),
        });
    }

    onTabChange(tab: string | undefined) {
        if (tab) {
            this.selectedTab.set(tab as SubtitlesTab);
        }
    }

    search(event: Event) {
        event.preventDefault();
        const language = this.searchLanguage();
        if (language) {
            this.searchRequest.set({ language: language.value, query: this.searchQuery().trim() });
        }
    }

    onCandidateChange(fileIds: string[]) {
        const fileId = fileIds[fileIds.length - 1];
        this.selectedCandidate.set(this.foundCandidates().find(candidate => candidate.fileId === fileId) ?? null);
    }

    onFileSelected(event: Event) {
        const fileInput = event.target as HTMLInputElement;
        const file = fileInput.files?.[0];
        fileInput.value = '';
        if (!file) {
            return;
        }

        this.uploadFile.set(file);

        const tags = file.name.toLowerCase().split('.').slice(0, -1);
        const language = this.languageOptions().find(option => tags.includes(option.value));
        this.uploadLanguage.set(language ?? UNKNOWN_LANGUAGE);
        this.uploadForced.set(tags.some(tag => FORCED_TAGS.includes(tag)));
        this.uploadHearingImpaired.set(tags.some(tag => HEARING_IMPAIRED_TAGS.includes(tag)));
    }

    save() {
        const candidate = this.selectedCandidate();
        const file = this.uploadFile();
        const request = this.selectedTab() === 'search' && candidate
            ? this.itemActionsService.downloadSubtitle(this.target(), candidate)
            : this.selectedTab() === 'upload' && file
                ? this.itemActionsService.uploadSubtitle(
                    this.target(),
                    file,
                    this.uploadLanguage().value,
                    this.uploadForced(),
                    this.uploadHearingImpaired(),
                )
                : null;

        if (request) {
            this.saving.set(true);
            request.subscribe({
                next: () => this.modal().close(),
                error: () => this.saving.set(false),
            });
        }
    }

    delete(subtitleId: number) {
        this.deleting.set(subtitleId);
        this.itemActionsService.deleteSubtitle(this.target(), subtitleId).subscribe({
            next: () => {
                this.deleting.set(null);
                this.current.reload();
            },
            error: () => this.deleting.set(null),
        });
    }

    cancel() {
        this.modal().close();
    }
}
