import { CastResponse } from '../../../api';

export function castKey(person: CastResponse): string {
    return `${person.personId}:${person.character ?? ''}`;
}
