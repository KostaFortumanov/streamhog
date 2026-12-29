import { Component, computed, input } from '@angular/core';
import { GpuUsageResponse, SystemUsageResponse } from '../../../../api';
import { FileSizePipe } from '../../file-size-pipe';
import { Resource } from '../../models/resource';
import { UsageChart } from '../usage-chart/usage-chart';

@Component({
    selector: 'streamhog-system-usage',
    imports: [UsageChart],
    templateUrl: './system-usage.html',
    styleUrl: './system-usage.scss',
})
export class SystemUsage {
    usage = input.required<SystemUsageResponse>();
    averaged = input.required<boolean>();

    private fileSizePipe = new FileSizePipe();
    private readonly percent = (value: number) => `${Math.round(value)}%`;
    private readonly size = (bytes: number) => this.fileSizePipe.transform(bytes);

    resources = computed<Resource[]>(() => {
        const samples = this.usage().samples;
        const latest = samples.at(-1);
        if (!latest) {
            return [];
        }
        const { cpu, memory, gpus } = latest;

        return [{
            id: 'cpu',
            name: 'CPU',
            points: samples.map(it => ({ timeMillis: it.timeMillis, value: it.cpu.percent })),
            max: 100,
            format: this.percent,
            details: [
                { label: 'Threads', value: cpu.threads.toString() },
                ...this.temperature(cpu.temperatureCelsius),
            ],
        }, {
            id: 'memory',
            name: 'Memory',
            points: samples.map(it => ({ timeMillis: it.timeMillis, value: it.memory.usedBytes })),
            max: memory.totalBytes,
            format: this.size,
            details: [
                { label: 'Total', value: this.size(memory.totalBytes) },
                { label: 'Available', value: this.size(memory.totalBytes - memory.usedBytes) },
            ],
        }, ...gpus.flatMap(gpu => this.gpuResources(gpu, gpus.length > 1 ? ` (${gpu.id})` : ''))];
    });

    missingGpu = computed(() => {
        const samples = this.usage().samples;
        if (!samples.length || samples.at(-1)!.gpus.length) {
            return undefined;
        }
        return samples.some(it => it.gpus.length)
            ? 'The GPU can\'t be read right now, it may be suspended.'
            : 'No supported GPU found. Usage is only available for AMD GPUs on Linux.';
    });

    // transcoding mostly uses the video engine, which isn't part of the general gpu usage
    private gpuResources(gpu: GpuUsageResponse, suffix: string): Resource[] {
        const samples = this.usage().samples.flatMap(({ timeMillis, gpus }) =>
            gpus.filter(it => it.id === gpu.id).map(it => ({ ...it, timeMillis })));
        const resources: Resource[] = [{
            id: gpu.id,
            name: `GPU${suffix}`,
            points: samples.map(it => ({ timeMillis: it.timeMillis, value: it.percent })),
            max: 100,
            format: this.percent,
            details: [
                ...(gpu.memoryUsedBytes == null || gpu.memoryTotalBytes == null ? [] : [
                    { label: 'Memory', value: `${this.size(gpu.memoryUsedBytes)} of ${this.size(gpu.memoryTotalBytes)}` },
                ]),
                ...this.temperature(gpu.temperatureCelsius),
            ],
        }];
        if (gpu.videoEnginePercent != null) {
            resources.push({
                id: `${gpu.id}-video`,
                name: `GPU video engine${suffix}`,
                points: samples.map(it => ({ timeMillis: it.timeMillis, value: it.videoEnginePercent ?? 0 })),
                max: 100,
                format: this.percent,
                details: [{ label: 'Used for', value: 'Transcoding video' }],
            });
        }
        return resources;
    }

    private temperature(celsius?: number | null) {
        return celsius == null ? [] : [{ label: 'Temperature', value: `${celsius} °C` }];
    }
}
