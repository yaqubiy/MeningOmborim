# MENING OMBORIM

Offline warehouse and equipment accountability Android application.

## Current milestone

The Android Studio project foundation is in place: Compose app entry point, a
Room schema for core warehouse records, and a dashboard whose figures are read
from the local database. Product/employee CRUD and quantity/asset issue/return
operations are implemented. CameraX and the bundled ML Kit model provide
offline scan and evidence capture; drawn signatures and consented face images
are stored in app-private files and linked to their transactions. Audit events
are chained with SHA-256. Reports, backup, and additional security remain
staged work.

## Requirements

- Android Studio with Android SDK Platform 35
- JDK 17
- Gradle 8.9

The Gradle wrapper targets Gradle 8.9 and is included. No network permission
is declared by the app. Build dependencies still need to be resolved by
Gradle during setup.

## Data model notes

- Products use `trackingType` to distinguish quantity-based stock from
  individually tracked equipment.
- Individual assets have independent inventory IDs, serial numbers, QR values,
  and barcode values.
- Quantity values use thousandths (`quantityMilli`) to avoid floating-point
  stock arithmetic.
- Transactions, transaction items, stock movements, and audit logs are kept
  separately so later corrections can preserve the original record.
