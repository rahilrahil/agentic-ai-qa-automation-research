# OrangeHRM database snapshot and reset

The application source Git tag does not contain MariaDB data. The controlled database script therefore keeps the local synthetic-data snapshot outside Git at `framework/artifacts/baselines/orangehrm_research.sql`.

Before creating or restoring a snapshot, stop OrangeHRM/Apache so no test is writing to the database. The database name and host are taken from the installed setup: `orangehrm_research` on `127.0.0.1:3306`.

```powershell
cd C:\Users\Raheel.ahmed\Documents\Codex\2026-11-07\ac\work\research-apps
.\framework\scripts\database\manage-orangehrm-database.ps1 -Mode Snapshot
.\framework\scripts\database\manage-orangehrm-database.ps1 -Mode Restore
```

The script uses the local MariaDB root account. If it has a password, provide it only through `ORANGEHRM_DB_ROOT_PASSWORD`; it is never written to the repository or printed. A reset is valid only after the database restore, application restart, health check and baseline login/employee-list smoke check all pass.
