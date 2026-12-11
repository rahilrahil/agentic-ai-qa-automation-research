# Application Baseline Manifest

## Scope

This manifest records the approved local baselines. It does not contain passwords, API keys, database contents or application runtime data.

| Field | OrangeHRM | OWASP Juice Shop |
| --- | --- | --- |
| Product | OrangeHRM Open Source | OWASP Juice Shop |
| Approved version | 5.9 | 20.3.0 |
| Local application directory | `applications/orangehrm-5.9` | `applications/juice-shop-20.3.0` |
| Download archive | `_downloads/orangehrm-5.9.zip` | `_downloads/juice-shop-20.3.0_node26_win32_x64.zip` |
| Archive SHA-256 | `F6E640F8B59E8D09F15EDCD24AC3D42BB52DCC4839A7D83F964DD798BC793F79` | `CDC0010D29C7C96DE2649714E002705A54B00E2CBD4B420E3E0796B1833AC9EE` |
| License found in local source | GNU General Public License v3.0 | MIT License |
| Default local URL | `http://localhost:8080/orangehrm/` | `http://localhost:3000/` |
| Required runtime | Apache, PHP and MariaDB | Node.js runtime |
| Local data/reset | MariaDB database `orangehrm_research`; snapshot outside Git under `framework/artifacts/baselines/` | Runtime SQLite data is restored from the application baseline between runs |
| Current health path | `web/index.php/auth/login` | Root URL |
| Credentials | Ignored local properties file or `ORANGEHRM_USERNAME`/`ORANGEHRM_PASSWORD`; never committed | Ignored local properties file or `JUICESHOP_USERNAME`/`JUICESHOP_PASSWORD`; never committed |
| Local baseline Git commit | `90cb2840cdf2871f9155ba8e9c187636a8df23f5` | `b3d4058939dceef99630df2d4707e5817aaf19c5` |
| Local baseline Git tag | `baseline-complete-orangehrm-5.9` | `baseline-complete-juice-shop-20.3.0` |

## Local operations

The root scripts are the controlled interface for selected services:

```powershell
.\start-research-apps.ps1
.\stop-research-apps.ps1
```

The default selection is controlled by `execution.applications` in `framework/src/main/resources/framework.properties`. A temporary `RESEARCH_APPLICATIONS` environment override can select the same supported application IDs for both Java and PowerShell lifecycle operations. The UI smoke script starts selected applications, waits for readiness and stops them unless instructed otherwise.

`restore-research-app-baselines.ps1 -Mode Prepare` verifies that selected application repositories are clean and at their recorded tags. `-Mode Restore` resets only that already-verified baseline suite back to the tag, removes Juice Shop's run-created `logs` and `data` files, and verifies a clean working tree.

## Baseline restoration status

The downloaded archives and checksums provide a recoverable baseline copy. Each selected application now also has its own local Git repository with a signed-off initial baseline commit and an annotated version tag recorded above. The applications remain excluded from the framework repository; their local repositories are the versioned application areas. Apache and MariaDB are bound to `127.0.0.1`; Juice Shop defaults to the same host through its committed runtime hardening change.

Before any controlled source fault is introduced, the project must record the clean baseline commit or checksum, a fault-specific branch or patch identifier, the scenario ID, and a verified restore step.

## Baseline verification record

On 16 November 2026, a controlled local smoke run confirmed baseline readiness for both selected applications. The same run showed that authenticated flows cannot run without the required environment credentials; this is intentional secret handling, not a baseline-readiness failure. The restore workflow then returned both application repositories to their recorded tags and verified clean working trees.
