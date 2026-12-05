# Pilot feasibility audit

This audit is generated from the frozen pilot register and the persisted repeat records. Run it from the framework directory with:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\audit-pilot-feasibility.ps1
```

The command writes the machine-readable result to `artifacts/pilot-feasibility-report.json` and fails if the retained pilot set does not contain exactly five records per candidate, if an unexpected candidate is present, or if any persisted record is not `PASSED`.

## Current execution evidence — 2 December 2026

- Ten retained pilot candidates were read from `docs/pilot-scenario-register.md`.
- Fifty separate repeat records were found under `artifacts/results/PILOT-*-repeat-*.json`.
- Every candidate has exactly five records.
- All fifty records have status `PASSED`.
- OrangeHRM (`http://localhost:8080/`) and Juice Shop (`http://localhost:3000/`) returned healthy responses during the audit.
- The Cucumber pilot lifecycle uses a fail-fast reset gate: a reset-verification failure persists an incomplete outcome and stops subsequent pilot execution.

## Scope boundary

This audit verifies the retained-candidate repeat set and application availability. The current `ScenarioRunRecord` schema does not persist per-repeat evidence paths, diagnosis output, risk decision, recovery outcome or oracle outcome. Those fields must be added and populated before the complete AI/healing feasibility and confidence-threshold analysis can be claimed. The final confidence threshold therefore remains intentionally unfrozen.
