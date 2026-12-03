# Phase 18.1 — Build and frontend test fixes

## Backend fixes

- Replaced oversized `Map.of(...)` calls in `CwruJavaMlService` and `RulJavaMlService` with `Map.ofEntries(...)`. Java's `Map.of` overloads accept at most ten key-value pairs.
- Updated CWRU MATLAB loading to write the uploaded multipart file to a temporary file and pass a `File` to JMatIO. The temporary file is removed in a `finally` block.

## Frontend test fixes

- `getByLabelText` already returns the file input nested inside its label; tests no longer call `querySelector('input')` on that input.
- Added explicit React Testing Library cleanup after each Vitest test to prevent elements from one test remaining in the DOM for the next test.

## Verification

Run `mvn clean test` in `backend`, then `npm install`, `npm test`, and `npm run build` in `frontend`. Maven and npm dependency installation were not available to complete in the packaging environment, so these commands must be run locally.
