# B2 sandbox verification

Verification date: 2026-12-03

Checks performed:

- OrangeHRM responded at `http://localhost:8080/orangehrm/web/index.php/auth/login` with HTTP 200.
- Juice Shop responded at `http://localhost:3000/` with HTTP 200.
- OrangeHRM Apache and MariaDB listeners were verified on `127.0.0.1` only after restart.
- Juice Shop listener was verified on `127.0.0.1` only after the local-loopback binding safety change.
- `stop-juice-shop-service.ps1` was executed; port 3000 stopped, then the pinned local service restarted successfully.
- `stop-orangehrm-service.ps1` was executed; ports 8080 and 3306 stopped, then the selected local services restarted successfully.
- The applications use local synthetic research data and no production/customer endpoint is configured in the framework properties.

The verified ignored manifest is `config/sandbox-interlocks.properties`. B2 remains limited to this local controlled environment; platform emergency controls are represented by the pinned service-stop paths and their verified shutdown behavior.
