# Firoza Stock — FIROZA ENTERPRISE Distribution Manager (Android)

Native Android application (Kotlin, Jetpack Compose, Material Design 3, Room SQLite, CameraX + ML Kit Barcode Scanning) rewritten from the FIROZA ENTERPRISE Product Distribution Management web app.

## Core Features
- **Bilingual UI (বাংলা / English)**: Runtime language switcher with localized strings, Bengali `Hind Siliguri` & `Space Grotesk` typography, and `Asia/Dhaka` date/time boundaries.
- **Role-Based Access & Security**: Local Room accounts with Owner (`admin`) and Salesman (`salesman`) roles, granular per-salesman action permissions (`sales`, `returns`, `retailer_manage`, `collect_payment`), self-lockout prevention, and access-change audit logs.
- **Stock Receipts & FIFO Costing**: Receive smartphones (15-digit Luhn-validated IMEIs) and button phones with supplier, purchase invoice reference, batch reference, and unit cost; FIFO lot consumption across issues, sales, and returns.
- **CameraX + ML Kit IMEI Scanner**: Live 1D/2D barcode scanning and manual 15-digit Luhn IMEI validation with vibration feedback.
- **Retailer & Supplier Ledgers**: Retailer due tracking with 30+ day FIFO aging, payment collection, supplier payable ledger, guarded supplier payments, and PDF/print receipts via Android `PrintManager` (Sales Invoice, Money Receipt, Supplier Payment Voucher, Retailer Ledger, Settlement Report, Overdue Table).
- **Dealer Payment Risk & Blocking**: Local risk scoring with stale-history detection, unattributed-return notices, direct dialer shortcut, and owner-confirmed dealer blocking.
- **Backup, Restore & Validated Cancellations**: Owner-only v3 JSON backup export/restore, safety-backup-gated reset, audited record edits/cancellations, and CSV exports.

## Local Demo Credentials
- **Owner**: `owner@firoza.com` / `FirozaOwner@2026`
- **Salesman**: `sr@firoza.com` / `FirozaSales@2026`
