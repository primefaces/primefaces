import { setup } from "./src/themeconfigurator.js";

// on jQuery ready, after DOMContentLoaded: the components of the page are complete then (p:colorPicker builds its
// picker on DOMContentLoaded)
window.$(setup);
