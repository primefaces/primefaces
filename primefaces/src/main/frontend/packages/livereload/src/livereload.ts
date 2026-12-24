/**
 * Reloads the page during development (`LiveReloadFaceletCacheFactory`) when one of the files of the view was changed or the
 * application was restarted. The HeadRenderer renders this script; it needs neither jQuery nor the PrimeFaces core.
 */

export interface LiveReloadState {
    /** Returns the time of the last change of the view. */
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
    const lastChange = response.ok ? Number(await response.text()) : NaN;
    if (!(lastChange > state.lastChange)) {
        return;
    }

    // stay on the page if the new version is broken: an error page would not reload when the problem is fixed;
    // the exception handler may redirect to an error page with the status 200
    const page = await fetch(location.href, { cache: "no-store" });
    state.lastChange = lastChange;
    if (page.ok && new URL(page.url).pathname === location.pathname) {
        // a reload after a non-AJAX postback would ask to submit the form again
        history.replaceState(history.state, "", location.href);
        location.reload();
    }
    else {
        console.error(`[PrimeFaces] Live reload: the changed page can not be rendered (HTTP ${page.status}, ${page.url}), see the server log.`);
    }
}
