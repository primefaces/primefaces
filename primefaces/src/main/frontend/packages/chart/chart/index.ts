import * as ChartJs from "chart.js";
import "chartjs-adapter-moment";
import zoomPlugin from "chartjs-plugin-zoom";

import { Chart as ChartComponent } from "./src/chart.js";
import { createChartJsGlobal, type ChartJsGlobal } from "./src/chart.global.js";

declare global {
    const Chart: ChartJsGlobal;
    interface Window {
        Chart: ChartJsGlobal;
    }
}

PrimeFaces.component.Chart = ChartComponent;

// Register all ChartJS components
const Chart = ChartJs.Chart
Chart.register(...ChartJs.registerables);

// Zoom plugin must be registered manually
ChartJs.Chart.register(zoomPlugin);

Object.assign(window, { Chart: createChartJsGlobal() });

declare global {
    namespace PrimeFaces {
        export interface ComponentRegistry {
            Chart: typeof ChartComponent;
        }
    }
}
