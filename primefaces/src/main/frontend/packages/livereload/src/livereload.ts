/**
 * Reloads the page during development (`LiveReloadFaceletCacheFactory`) when one of the files of the view was changed or the
 * application was restarted. The HeadRenderer renders this script; it needs neither jQuery nor the PrimeFaces core.
 */
import { showError } from "./erroroverlay.js";

export interface LiveReloadState {
    /** Returns the time of the last change of the view, and of the last change that is not a stylesheet. */
    url: string;
    /** Changes up to this time are already part of the page or were already handled. */
    lastChange: number;
}

const INTERVAL = 1000;

export function startLiveReload(state: LiveReloadState): void {
    const poll = async () => {
        try {
            if (!document.hidden) {
                await check(state);
            }
        }
        catch {
            // the server is not reachable, e.g. during a restart
        }
        setTimeout(poll, INTERVAL);
    };
    setTimeout(poll, INTERVAL);
}

async function check(state: LiveReloadState): Promise<void> {
    const response = await fetch(state.url, { cache: "no-store" });
    const [lastChange = NaN, lastReload = NaN] = response.ok ? (await response.text()).split(",").map(Number) : [];
    if (!(lastChange > state.lastChange)) {
        return;
    }

    if (lastReload <= state.lastChange) {
        state.lastChange = lastChange;
        await refreshStylesheets(lastChange);
        return;
    }

    // stay on the page if the new version is broken: an error page would not reload when the problem is fixed;
    // with the header, the LiveReloadExceptionHandler returns the exception instead of an error page
    const page = await fetch(location.href, { cache: "no-store", headers: { "X-PrimeFaces-LiveReload": "true" } });
    const content = await page.text();
    state.lastChange = lastChange;
    if (!showError(page, content)) {
        // a reload after a non-AJAX postback would ask to submit the form again
        history.replaceState(history.state, "", location.href);
        location.reload();
    }
}

/** Replaces each stylesheet when its new version is loaded, so the page is never without styles. */
async function refreshStylesheets(version: number): Promise<void> {
    const links = [...document.querySelectorAll<HTMLLinkElement>("link[rel~='stylesheet'][href]:not([disabled])")]
        .filter(link => new URL(link.href).origin === location.origin);

    await Promise.all(links.map(link => new Promise<void>(resolve => {
        const url = new URL(link.href);
        url.searchParams.set("pflr", String(version));

        const replacement = link.cloneNode() as HTMLLinkElement;
        replacement.href = url.href;
        replacement.onload = () => {
            link.remove();
            resolve();
        };
        replacement.onerror = () => {
            replacement.remove();
            resolve();
        };
        link.after(replacement);
    })));
}
