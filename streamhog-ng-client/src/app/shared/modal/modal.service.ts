import {
    ApplicationRef,
    ComponentRef,
    createComponent,
    EnvironmentInjector,
    inject,
    Injectable,
    OutputEmitterRef,
    Type,
} from '@angular/core';

export interface ModalComponent {
    closed: OutputEmitterRef<void>;
}

@Injectable({ providedIn: 'root' })
export class ModalService {
    private appRef = inject(ApplicationRef);
    private injector = inject(EnvironmentInjector);

    open<C extends ModalComponent>(component: Type<C>, inputs: Partial<Record<keyof C, unknown>> = {}): ComponentRef<C> {
        const ref = createComponent(component, { environmentInjector: this.injector });
        Object.entries(inputs).forEach(([name, value]) => ref.setInput(name, value));

        this.appRef.attachView(ref.hostView);
        document.body.appendChild(ref.location.nativeElement);

        const subscription = ref.instance.closed.subscribe(() => {
            subscription.unsubscribe();
            this.appRef.detachView(ref.hostView);
            ref.destroy();
        });

        return ref;
    }
}
