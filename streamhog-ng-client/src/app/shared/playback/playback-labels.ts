import { PlaybackResponse, TranscodeReason } from '../../../api';

const REASON_LABELS: Record<TranscodeReason, string> = {
    CONTAINER_NOT_SUPPORTED: 'Container not supported',
    VIDEO_CODEC_NOT_SUPPORTED: 'Video codec not supported',
    AUDIO_CODEC_NOT_SUPPORTED: 'Audio codec not supported',
    BITRATE_TOO_HIGH: 'Bitrate too high',
    AUDIO_TRACK_NOT_DEFAULT: 'Audio track selection',
    SUBTITLE_BURN_IN: 'Subtitle burn in',
};

export function transcodeReasons({ reasons }: PlaybackResponse) {
    return reasons.map(it => REASON_LABELS[it]).join(', ');
}

export function videoSource({ video }: PlaybackResponse) {
    return [
        video.codec,
        video.profile,
        resolution(video.width, video.height),
        video.bitDepth ? `${video.bitDepth}-bit` : undefined,
        video.hdr ? 'HDR' : undefined,
    ].filter(Boolean).join(' ');
}

export function videoTarget({ method, video }: PlaybackResponse) {
    if (video.action === 'COPY') {
        return method === 'TRANSCODE' ? 'Copy' : undefined;
    }
    return [video.encoder, resolution(video.outputWidth, video.outputHeight)].filter(Boolean).join(' ');
}

export function videoPipeline({ video }: PlaybackResponse) {
    if (video.action === 'COPY') {
        return undefined;
    }
    return [
        video.hardwareAcceleration === 'NONE' ? 'Software' : video.hardwareAcceleration,
        video.hardwareAcceleration !== 'NONE' ? (video.hardwareDecode ? 'HW decode' : 'SW decode') : undefined,
        video.toneMapping !== 'NONE' ? `Tone mapping (${video.toneMapping.toLowerCase()})` : undefined,
    ].filter(Boolean).join(', ');
}

export function audioSource({ audio }: PlaybackResponse) {
    return audio ? [audio.codec, audio.profile, channelCount(audio.channels)].filter(Boolean).join(' ') : undefined;
}

export function audioTarget({ method, audio }: PlaybackResponse) {
    if (!audio) {
        return undefined;
    }
    if (audio.action === 'COPY') {
        return method === 'TRANSCODE' ? 'Copy' : undefined;
    }
    return [audio.encoder, channelCount(audio.outputChannels), audio.bitrate].filter(Boolean).join(' ');
}

export function bitrateLabel(bitsPerSecond: number) {
    return bitsPerSecond >= 1_000_000
        ? `${(bitsPerSecond / 1_000_000).toFixed(1)} Mbps`
        : `${Math.round(bitsPerSecond / 1000)} kbps`;
}

function resolution(width?: number | null, height?: number | null) {
    return width && height ? `${width}×${height}` : undefined;
}

function channelCount(channels?: number | null) {
    return channels ? `${channels}ch` : undefined;
}
