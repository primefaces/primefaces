import { showMessage } from "./erroroverlay.js";

/** The used parts of the PrimeFaces core, which is not available on each page. */
interface PrimeFacesCore {
    ajax: { Utils: { handleError: (name: string, message: string) => void } };
}

/**
 * Shows AJAX errors in the overlay instead of calling a `p:ajaxExceptionHandler` or opening an error page.
 * For an exception, the LiveReloadExceptionHandler sends the stack trace as message.
 */
export function registerAjaxErrorHandler(): void {
    const core = (window as { PrimeFaces?: PrimeFacesCore }).PrimeFaces;
    if (core) {
        core.ajax.Utils.handleError = (_name, message) => showMessage("The AJAX request failed", message);
    }
}
