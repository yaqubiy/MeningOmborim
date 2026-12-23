package uz.meningomborim.app

import android.app.Application
import uz.meningomborim.app.data.local.WarehouseDatabase

class WarehouseApplication : Application() {
    val database: WarehouseDatabase by lazy {
        WarehouseDatabase.create(this)
    }
}
