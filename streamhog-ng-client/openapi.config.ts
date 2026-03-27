import { GeneratorConfig } from 'ng-openapi';

export default {
    input: 'http://localhost:8080/api-docs',
    output: './src/api',
    clientName: 'StreamHogApi',
    options: {
        dateType: 'string',
        enumStyle: 'union',
    },
} as GeneratorConfig;
