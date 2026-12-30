import { ParentalRatingResponse } from '../../api';

export interface ParentalLimitOption {
    age: number | undefined;
    label: string;
}

const NO_LIMIT: ParentalLimitOption = { age: undefined, label: 'No limit' };

export function parentalLimitOptions(ratings: ParentalRatingResponse[]): ParentalLimitOption[] {
    const ages = [...new Set(ratings.map(it => it.age))].sort((a, b) => a - b).slice(0, -1);
    return [NO_LIMIT, ...ages.map(age => parentalLimitOption(age, ratings))];
}

export function parentalLimitOption(
    age: number | null | undefined,
    ratings: ParentalRatingResponse[],
): ParentalLimitOption {
    if (age == null) {
        return NO_LIMIT;
    }
    const name = age === 0 ? 'All ages' : `Up to ${age}`;
    const labels = ratings.filter(it => it.age === age).map(it => it.label);
    return { age, label: labels.length ? `${name} (${labels.join(', ')})` : name };
}
