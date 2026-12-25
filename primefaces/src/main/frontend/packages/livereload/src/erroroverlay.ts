const ID = "pf-livereload-error";
/** Written by the LiveReloadExceptionHandler in front of the stack trace, maybe after a part of the page. */
const MARKER = "PrimeFacesLiveReloadError:";

/**
 * Shows why the changed page can not be rendered.
 *
 * @returns `false` if the page has no error
 */
export function showError(page: Response, content: string): boolean {
    const marker = content.indexOf(MARKER);
    if (marker >= 0) {
        showMessage("The changed page can not be rendered", content.substring(marker + MARKER.length));
        return true;
    }

    if (!page.ok) {
        // not a Faces exception: the error page of the server, without scripts
        const frame = document.createElement("iframe");
        frame.setAttribute("sandbox", "");
        frame.style.cssText = "height:90vh;border:0;background:#fff";
        frame.srcdoc = content;
        show(`The changed page can not be rendered (HTTP ${page.status})`, frame);
        return true;
    }

    if (new URL(page.url).pathname !== location.pathname) {
        const text = document.createElement("div");
        text.style.cssText = "padding:16px";
        text.textContent = `It redirects to ${page.url}, see the server log if this is an error page.`;
        show("The changed page was not reloaded", text);
        return true;
    }

    return false;
}

/** Shows a message or stack trace. */
export function showMessage(title: string, message: string): void {
    const pre = document.createElement("pre");
    pre.style.cssText = "margin:0;padding:16px;overflow:auto;white-space:pre-wrap;overflow-wrap:anywhere;font:13px/1.5 monospace;color:inherit;background:none;border:0";
    pre.textContent = message;
    show(title, pre);
}

function show(title: string, content: HTMLElement): void {
    document.getElementById(ID)?.remove();

    // only inline styles set by script: independent of the styles of the page and allowed by a strict CSP
    const overlay = document.createElement("div");
    overlay.id = ID;
    overlay.setAttribute("role", "alert");
    overlay.style.cssText = "position:fixed;top:5vh;left:5vw;right:5vw;max-height:90vh;z-index:2147483647;display:flex;flex-direction:column;direction:ltr;text-align:left;"
        + "font:14px/1.5 sans-serif;color:#f1f5f9;background:#0f172a;border-top:4px solid #ef4444;border-radius:6px;box-shadow:0 0 0 100vmax rgba(0,0,0,.5);overflow:hidden";

    const header = document.createElement("div");
    header.style.cssText = "display:flex;justify-content:space-between;align-items:center;gap:16px;padding:12px 16px;font-weight:bold;color:#fca5a5";
    header.textContent = title;

    const close = document.createElement("button");
    close.type = "button";
    close.textContent = "Close";
    close.style.cssText = "padding:4px 12px;font:inherit;color:inherit;background:none;border:1px solid currentColor;border-radius:4px;cursor:pointer";
    close.onclick = () => overlay.remove();

    header.append(close);
    overlay.append(header, content);
    document.documentElement.append(overlay);
}
