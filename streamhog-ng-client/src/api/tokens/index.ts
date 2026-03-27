import { InjectionToken } from "@angular/core";
import { HttpInterceptor, HttpContextToken } from "@angular/common/http";

/**
 * Injection token for the StreamHogApi client base API path
 */
export const BASE_PATH_STREAMHOGAPI = new InjectionToken<string>('BASE_PATH_STREAMHOGAPI', {
    providedIn: 'root',
    factory: () => '/api', // Default fallback
});
/**
 * Injection token for the StreamHogApi client HTTP interceptor instances
 */
export const HTTP_INTERCEPTORS_STREAMHOGAPI = new InjectionToken<HttpInterceptor[]>('HTTP_INTERCEPTORS_STREAMHOGAPI', {
    providedIn: 'root',
    factory: () => [], // Default empty array
});
/**
 * HttpContext token to identify requests belonging to the StreamHogApi client
 */
export const CLIENT_CONTEXT_TOKEN_STREAMHOGAPI = new HttpContextToken<string>(() => 'StreamHogApi');
