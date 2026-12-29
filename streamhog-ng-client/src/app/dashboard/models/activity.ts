import { ActivePlaybackResponse } from '../../../api';

export interface Activity {
    playbacks: ActivePlaybackResponse[];
    receivedAt: number;
}
