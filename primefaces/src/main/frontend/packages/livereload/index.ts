import { registerAjaxErrorHandler } from "./src/ajaxerror.js";
import { startLiveReload, type LiveReloadState } from "./src/livereload.js";

declare global {
    interface Window {
        /**
         * State of the live reload during development, see `LiveReloadFaceletCacheFactory`.
         */
        PrimeFacesLiveReload?: LiveReloadState;
    }
}

// not document.currentScript: jQuery executes the script in another element when the head is updated by AJAX
const script = document.querySelector<HTMLScriptElement>("script[data-rendered]");
if (script) {
    const state = { url: script.dataset.url ?? "", lastChange: Number(script.dataset.rendered) };
    if (window.PrimeFacesLiveReload) {
        // the head was updated by AJAX: keep the running timer
        Object.assign(window.PrimeFacesLiveReload, state);
    }
    else {
        window.PrimeFacesLiveReload = state;
        startLiveReload(state);
        // the PrimeFaces core is loaded after this script
        document.addEventListener("DOMContentLoaded", registerAjaxErrorHandler);
    }
}
