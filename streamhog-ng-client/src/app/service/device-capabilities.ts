import { Injectable } from '@angular/core';
import Hls from 'hls.js';
import { ClientCapabilities, CodecCapability } from '../../api';

interface ProfileProbe {
    profile: string;
    codec: (level: number) => string;
    levels: number[];
    bitDepth: number;
}

// h264 levels are reported by ffprobe as level * 10, the codec string uses the same value in hex
const H264_LEVELS = [52, 51, 50, 42, 41, 40, 32, 31, 30];
// hevc levels are reported by ffprobe as level * 30, same as the codec string
const HEVC_LEVELS = [186, 183, 180, 156, 153, 150, 123, 120, 93];

const hex = (level: number) => level.toString(16).toUpperCase().padStart(2, '0');

const VIDEO_PROBES: Record<string, ProfileProbe[]> = {
    h264: [
        { profile: 'High', codec: l => `avc1.6400${hex(l)}`, levels: H264_LEVELS, bitDepth: 8 },
        { profile: 'Main', codec: l => `avc1.4D40${hex(l)}`, levels: H264_LEVELS, bitDepth: 8 },
        { profile: 'Constrained Baseline|Baseline', codec: l => `avc1.42E0${hex(l)}`, levels: H264_LEVELS, bitDepth: 8 },
    ],
    hevc: [
        { profile: 'Main', codec: l => `hvc1.1.6.L${l}.B0`, levels: HEVC_LEVELS, bitDepth: 8 },
        { profile: 'Main 10', codec: l => `hvc1.2.4.L${l}.B0`, levels: HEVC_LEVELS, bitDepth: 10 },
    ],
    vp9: [
        { profile: 'Profile 0', codec: () => 'vp09.00.51.08', levels: [0], bitDepth: 8 },
        { profile: 'Profile 2', codec: () => 'vp09.02.51.10', levels: [0], bitDepth: 10 },
    ],
    av1: [
        { profile: 'Main', codec: () => 'av01.0.15M.08', levels: [0], bitDepth: 8 },
        { profile: 'Main', codec: () => 'av01.0.15M.10', levels: [0], bitDepth: 10 },
    ],
};

const AUDIO_PROBES: Record<string, string[]> = {
    aac: ['audio/mp4; codecs="mp4a.40.2"'],
    mp3: ['audio/mpeg', 'audio/mp4; codecs="mp4a.69"'],
    opus: ['audio/webm; codecs="opus"', 'audio/mp4; codecs="opus"'],
    vorbis: ['audio/webm; codecs="vorbis"'],
    flac: ['audio/flac', 'audio/mp4; codecs="flac"'],
    ac3: ['audio/mp4; codecs="ac-3"'],
    eac3: ['audio/mp4; codecs="ec-3"'],
};

@Injectable({
    providedIn: 'root',
})
export class DeviceCapabilities {
    private video = document.createElement('video');
    private capabilities?: ClientCapabilities;

    get(): ClientCapabilities {
        this.capabilities ??= {
            containers: this.containers(),
            videoCodecs: this.videoCodecs(),
            audioCodecs: this.audioCodecs(),
            hls: this.supportsHls(),
        };
        return this.capabilities;
    }

    supportsNativeHls(): boolean {
        return this.video.canPlayType('application/vnd.apple.mpegurl') !== '';
    }

    supportsHls(): boolean {
        return Hls.isSupported() || this.supportsNativeHls();
    }

    private containers(): string[] {
        const containers = ['mp4'];
        if (this.canPlay('video/webm')) {
            containers.push('webm');
        }
        // chromium plays matroska files, but doesn't admit it through canPlayType
        const chromium = 'chrome' in window || navigator.userAgent.includes('Chrome');
        if (this.canPlay('video/x-matroska') || chromium) {
            containers.push('matroska');
        }
        return containers;
    }

    private videoCodecs(): CodecCapability[] {
        return Object.entries(VIDEO_PROBES).flatMap(([codec, probes]) =>
            probes.flatMap(probe => {
                const level = probe.levels.find(level => this.canPlay(`video/mp4; codecs="${probe.codec(level)}"`));
                if (level === undefined) {
                    return [];
                }
                const conditions = [
                    `profile matches '${probe.profile}'`,
                    `bitDepth <= ${probe.bitDepth}`,
                ];
                if (level > 0) {
                    conditions.push(`level <= ${level}`);
                }
                // safari only plays HEVC tagged hvc1 in mp4, hev1 files fail to decode.
                // direct play goes through the video element, so ask it and not MediaSource
                const sampleEntry = probe.codec(level);
                const hev1 = `video/mp4; codecs="${sampleEntry.replace('hvc1', 'hev1')}"`;
                if (sampleEntry.startsWith('hvc1') && this.video.canPlayType(hev1) === '') {
                    conditions.push(`codecTag != 'hev1'`);
                }
                return [{ codec, conditions }];
            }),
        );
    }

    private audioCodecs(): CodecCapability[] {
        return Object.entries(AUDIO_PROBES)
            .filter(([, types]) => types.some(type => this.canPlay(type)))
            .map(([codec]) => ({ codec, conditions: [] }));
    }

    private canPlay(type: string): boolean {
        return this.video.canPlayType(type) !== '' ||
            ('MediaSource' in window && MediaSource.isTypeSupported(type));
    }
}
