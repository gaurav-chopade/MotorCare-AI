# Phase 12 — Google Charts analytics dashboards

## Summary

Phase 12 adds Google Charts pie charts to the React dashboard using the `react-google-charts` package. Charts are based on authenticated workspace data already returned by the backend; no sample chart values are inserted.

## Charts added

### Overview
- **Condition distribution:** healthy, warning and critical reading totals from `GET /api/analyses/analytics`.
- **Fleet status:** registered motor counts grouped by their current status from `GET /api/motors`.
- **Maintenance work orders:** task counts grouped by status from `GET /api/maintenance`.

### Analysis History
- **Reading condition breakdown:** healthy, warning and critical reading totals.
- **Analysis run outcomes:** saved analysis run counts grouped by overall status.

The analysis analytics request now runs on both the Overview and Analysis History pages. Empty states are shown when no records exist, rather than displaying invented numbers.

## Implementation

- Added `react-google-charts` to `frontend/package.json`.
- Added a reusable `GooglePiePanel` React component.
- Uses Google Charts `PieChart` with a doughnut-style hole, percentage labels, legend and tooltips.
- Chart cards use a responsive grid for desktop, tablet and mobile layouts.
- Existing Recharts activity and sensor trend charts are retained.

## Setup

From `MotorCare-AI/frontend` run:

```bash
npm install
npm run dev
```

The Google Charts loader retrieves the chart library from Google's chart loader at runtime, so the browser needs internet access to render these pie charts. Other dashboard data still comes from the local backend APIs.

## Data notes

- Condition counts represent saved AI analysis outputs, not real-time sensor-derived diagnostic certainty.
- Fleet status counts represent motor inventory status fields.
- Maintenance counts represent work-order workflow status.
- No telemetry readings are assigned healthy/warning/critical labels by this chart feature. A separate validated telemetry classification pipeline is required before plotting telemetry health categories.

## Validation and limitations

- JSX syntax parsed successfully using the TypeScript JSX parser.
- `package.json` parsed successfully and includes `react-google-charts`.
- Full dependency installation and Vite production build were not completed in this environment because the npm install attempt timed out.
- Maven, MySQL migration execution and full Docker end-to-end tests were not run in this phase.
