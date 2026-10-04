export const MIN_PASSWORD_LENGTH = 8;

export function passwordError(password: string, confirmPassword: string): string | undefined {
    if (password.length < MIN_PASSWORD_LENGTH) {
        return `Use at least ${MIN_PASSWORD_LENGTH} characters`;
    }
    if (password !== confirmPassword) {
        return 'Passwords don\'t match';
    }
    return undefined;
}
