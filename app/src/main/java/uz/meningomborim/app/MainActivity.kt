package uz.meningomborim.app

import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import uz.meningomborim.app.data.WarehouseRepository
import uz.meningomborim.app.data.local.DashboardStats
import uz.meningomborim.app.data.local.AuditLogEntity
import uz.meningomborim.app.data.local.EmployeeEntity
import uz.meningomborim.app.data.local.IndividualAssetEntity
import uz.meningomborim.app.data.local.ProductEntity
import uz.meningomborim.app.data.local.OpenReturnRow
import uz.meningomborim.app.data.local.TransactionEntity
import uz.meningomborim.app.ui.CameraDialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = (application as WarehouseApplication).database

        setContent {
            val repository = remember(database) { WarehouseRepository(database) }
            val stats by remember(database) {
                database.dashboardDao().observeStats(System.currentTimeMillis())
            }.collectAsState(
                initial = DashboardStats(0, 0, 0, 0, 0, 0, 0)
            )
            val recentTransactions by remember(database) {
                database.dashboardDao().observeRecentTransactions()
            }.collectAsState(initial = emptyList())

            WarehouseTheme {
                AppNavigation(repository, stats, recentTransactions)
            }
        }
    }
}

@Composable
private fun WarehouseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color(0xFF6D8DFF),
            secondary = Color(0xFF54D6C8),
            background = Color(0xFF0A0D16),
            surface = Color(0xFF151A27),
            onBackground = Color(0xFFF4F6FF),
            onSurface = Color(0xFFF4F6FF)
        ),
        content = content
    )
}

@Composable
private fun AppNavigation(
    repository: WarehouseRepository,
    stats: DashboardStats,
    recentTransactions: List<TransactionEntity>
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = Color(0xFF090B12),
        bottomBar = {
            NavigationBar(containerColor = Color(0xF0161C2B)) {
                listOf(
                    "dashboard" to "Bosh sahifa",
                    "products" to "Mahsulotlar",
                    "assets" to "Texnika",
                    "employees" to "Ishchilar",
                    "issue" to "Berish",
                    "returns" to "Qaytarish",
                    "scan" to "Skaner",
                    "audit" to "Audit"
                ).forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.first,
                        onClick = {
                            navController.navigate(item.first) {
                                launchSingleTop = true
                                popUpTo("dashboard") { saveState = true }
                                restoreState = true
                            }
                        },
                        label = { Text(item.second) },
                        icon = { Text(item.second.take(1)) }
                    )
                }
            }

            /*
            @Composable
            private fun IssueScreen(repository: WarehouseRepository) {
                var selectedEmployee by remember { mutableStateOf<EmployeeEntity?>(null) }
                var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
                var selectedAsset by remember { mutableStateOf<IndividualAssetEntity?>(null) }
                var quantity by remember { mutableStateOf("1") }
                var dueDays by remember { mutableStateOf("7") }
                var mustReturn by remember { mutableStateOf(true) }
                var condition by remember { mutableStateOf("GOOD") }
                var note by remember { mutableStateOf("") }
                var message by remember { mutableStateOf<String?>(null) }
                val scope = rememberCoroutineScope()
                val employees by repository.observeEmployees().collectAsState(initial = emptyList())
                val quantityProducts by repository.observeProducts().collectAsState(initial = emptyList())
                val assets by repository.observeAssets().collectAsState(initial = emptyList())

                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF090B12))
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                ) {
                    Text("Buyum berish", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 14.dp, bottom = 20.dp)
                    ) {
                        item {
                            Text("1. Ishchini tanlang", color = Color(0xFFB9C4DA), fontWeight = FontWeight.SemiBold)
                            if (employees.isEmpty()) {
                                Text("Avval ishchi qo‘shing", color = Color(0xFFFF777E), modifier = Modifier.padding(top = 6.dp))
                        }
                        items(employees, key = { it.id }) { employee ->
                            Card(
                                onClick = { selectedEmployee = employee },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedEmployee?.id == employee.id) Color(0xCC465C9A) else Color(0xCC1B2232)
                                )
                            ) {
                                Text(employee.fullName, color = Color.White, modifier = Modifier.padding(14.dp))
                            }
                        }
                        item {
                            Text("2. Buyumni tanlang", color = Color(0xFFB9C4DA), fontWeight = FontWeight.SemiBold)
                        }
                        items(quantityProducts, key = { it.id }) { product ->
                            Card(
                                onClick = {
                                    selectedProduct = product
                                    selectedAsset = null
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedProduct?.id == product.id) Color(0xCC465C9A) else Color(0xCC1B2232)
                                )
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(product.name, color = Color.White)
                                    Text(
                                        if (product.trackingType == "QUANTITY")
                                            "Mavjud: ${formatMilli(product.stockQuantityMilli)} ${product.unit}"
                                        else "Alohida texnika",
                                        color = Color(0xFFB4BED2),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        if (selectedProduct?.trackingType == "ASSET") {
                            item { Text("3. Aktivni tanlang", color = Color(0xFFB9C4DA), fontWeight = FontWeight.SemiBold) }
                            items(assets.filter { it.productId == selectedProduct?.id && it.status == "AVAILABLE" }, key = { it.id }) { asset ->
                                Card(
                                    onClick = { selectedAsset = asset },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedAsset?.id == asset.id) Color(0xCC465C9A) else Color(0xCC1B2232)
                                    )
                                ) {
                                    Text(asset.inventoryCode, color = Color.White, modifier = Modifier.padding(14.dp))
                                }
                            }
                        }
                        item {
                            if (selectedProduct?.trackingType != "ASSET") {
                                OutlinedTextField(quantity, { quantity = it }, label = { Text("Miqdor") }, modifier = Modifier.fillMaxWidth())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { mustReturn = true }) {
                                    Text(if (mustReturn) "• Qaytarilishi kerak" else "Qaytarilishi kerak")
                                }
                                OutlinedButton(onClick = { mustReturn = false }) {
                                    Text(if (!mustReturn) "• Qaytarilmaydi" else "Qaytarilmaydi")
                                }
                            }
                            if (mustReturn) {
                                OutlinedTextField(dueDays, { dueDays = it }, label = { Text("Qaytarish muddati (kun)") }, modifier = Modifier.fillMaxWidth())
                            }
                            OutlinedTextField(condition, { condition = it }, label = { Text("Holati: GOOD / USED / DAMAGED / BROKEN") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(note, { note = it }, label = { Text("Izoh") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                enabled = selectedEmployee != null && selectedProduct != null &&
                                    (selectedProduct?.trackingType != "ASSET" || selectedAsset != null),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                onClick = {
                                    val employee = selectedEmployee!!
                                    val product = selectedProduct!!
                                    val quantityMilli = ((quantity.replace(',', '.').toDoubleOrNull() ?: 0.0) * 1000).toLong()
                                    val days = dueDays.toLongOrNull()?.coerceIn(1, 3650) ?: 7
                                    scope.launch {
                                        val result = repository.issue(
                                            WarehouseRepository.IssueRequest(
                                                employeeId = employee.id,
                                                productId = product.id,
                                                assetId = if (product.trackingType == "ASSET") selectedAsset?.id else null,
                                                quantityMilli = quantityMilli,
                                                mustReturn = mustReturn,
                                                dueAt = if (mustReturn) System.currentTimeMillis() + days * 24 * 60 * 60 * 1000 else null,
                                                condition = condition.trim().ifBlank { "GOOD" },
                                                note = note.trim().ifBlank { null }
                                            )
                                        )
                                        message = result.fold(
                                            onSuccess = { "Berish saqlandi: ${it.take(8)}" },
                                            onFailure = { it.message ?: "Berish bajarilmadi" }
                                        )
                                    }
                                }
                            ) { Text("Tasdiqlash va saqlash") }
                            message?.let {
                                Text(it, color = if (it.startsWith("Berish saqlandi")) Color(0xFF67D6B2) else Color(0xFFFF777E), modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }

            @Composable
            private fun ReturnsScreen(repository: WarehouseRepository) {
                val openReturns by repository.observeOpenReturns().collectAsState(initial = emptyList())
                var selected by remember { mutableStateOf<OpenReturnRow?>(null) }
                var quantity by remember { mutableStateOf("1") }
                var condition by remember { mutableStateOf("GOOD") }
                var note by remember { mutableStateOf("") }
                var message by remember { mutableStateOf<String?>(null) }
                val scope = rememberCoroutineScope()

                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF090B12))
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                ) {
                    Text("Qaytarish", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                    if (openReturns.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Qaytarilishi kerak bo‘lgan buyum yo‘q", color = Color(0xFF9CA6BC))
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(openReturns, key = { it.itemId }) { row ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xCC1B2232)),
                                    shape = RoundedCornerShape(18.dp),
                                    onClick = {
                                        selected = row
                                        quantity = if (row.assetId == null) formatMilli(row.outstandingQuantityMilli) else "1"
                                    }
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(row.employeeName, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(row.productName, color = Color(0xFFB4BED2), modifier = Modifier.padding(top = 4.dp))
                                        Text(
                                            if (row.assetId != null) "Texnika" else "Qolgan miqdor: ${formatMilli(row.outstandingQuantityMilli)}",
                                            color = if (row.dueAt != null && row.dueAt!! < System.currentTimeMillis()) Color(0xFFFF777E) else Color(0xFF67D6B2),
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    message?.let { Text(it, color = Color(0xFF67D6B2), modifier = Modifier.padding(top = 8.dp)) }
                }

                selected?.let { row ->
                    AlertDialog(
                        onDismissRequest = { selected = null },
                        title = { Text("Qaytarishni tasdiqlash") },
                        text = {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    if (row.assetId == null) {
                                        OutlinedTextField(quantity, { quantity = it }, label = { Text("Qaytarilayotgan miqdor") }, modifier = Modifier.fillMaxWidth())
                                    }
                                    OutlinedTextField(condition, { condition = it }, label = { Text("Holati") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(note, { note = it }, label = { Text("Izoh") }, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val amount = if (row.assetId == null)
                                    ((quantity.replace(',', '.').toDoubleOrNull() ?: 0.0) * 1000).toLong()
                                else 1000
                                scope.launch {
                                    val result = repository.returnQuantity(row.itemId, amount, condition, note.ifBlank { null })
                                    message = result.fold(
                                        onSuccess = { "Qaytarish saqlandi: ${it.take(8)}" },
                                        onFailure = { it.message ?: "Qaytarish bajarilmadi" }
                                    )
                                    selected = null
                                }
                            }) { Text("Qaytarish") }
                        },
                        dismissButton = { TextButton(onClick = { selected = null }) { Text("Bekor qilish") } }
                    )
                }
            }
            */
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding)
        ) {
            composable("dashboard") {
                DashboardScreen(stats, recentTransactions)
            }
            composable("products") {
                ProductsScreen(repository)
            }
            composable("assets") {
                AssetsScreen(repository)
            }
            composable("employees") {
                EmployeesScreen(repository)
            }
            composable("issue") {
                IssueScreen(repository)
            }
            composable("returns") {
                ReturnsScreen(repository)
            }
            composable("scan") {
                ScanScreen(repository)
            }
            composable("audit") {
                AuditScreen(repository)
            }
        }
    }
}

@Composable
private fun AssetsScreen(repository: WarehouseRepository) {
    val assets by repository.observeAssets().collectAsState(initial = emptyList())
    val products by repository.observeProducts().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var scannedBarcode by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val visible = assets.filter {
        query.isBlank() || listOfNotNull(
            it.inventoryCode, it.serialNumber, it.barcodeValue, it.qrValue
        ).any { field -> field.contains(query, ignoreCase = true) }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF090B12))
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Texnika", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Button(onClick = { scannedBarcode = null; saveError = null; showCreate = true }) { Text("+ Aktiv") }
        }
        OutlinedTextField(
            query, { query = it }, label = { Text("Inventar / seriya / kod") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), singleLine = true
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.id }) { asset ->
                val product = products.firstOrNull { it.id == asset.productId }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xCC1B2232))) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(product?.name ?: "Texnika", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Inventar: ${asset.inventoryCode}", color = Color(0xFFB4BED2))
                        Text("Seriya: ${asset.serialNumber ?: "—"} · Shtrix-kod: ${asset.barcodeValue ?: "—"}", color = Color(0xFFB4BED2), fontSize = 12.sp)
                        Text("${asset.status} · ${asset.condition}", color = Color(0xFF67D6B2), fontSize = 12.sp)
                        asset.qrValue?.let { value ->
                            val qr = remember(value) { createCodeBitmap(value, BarcodeFormat.QR_CODE, 220, 220) }
                            qr?.let {
                                Image(it.asImageBitmap(), contentDescription = "QR ${asset.inventoryCode}", modifier = Modifier.size(120.dp).padding(top = 8.dp))
                            }
                            Text("QR: $value", color = Color(0xFF8996B0), fontSize = 10.sp)
                        }
                        asset.barcodeValue?.let { value ->
                            val barcode = remember(value) { createCodeBitmap(value, BarcodeFormat.CODE_128, 640, 150) }
                            barcode?.let {
                                Image(
                                    it.asImageBitmap(),
                                    contentDescription = "Shtrix-kod ${asset.inventoryCode}",
                                    modifier = Modifier.fillMaxWidth().height(55.dp).padding(top = 6.dp)
                                )
                            }
                            Text(value, color = Color(0xFF8996B0), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AssetDialog(
            products = products.filter { it.trackingType == "ASSET" },
            initialBarcode = scannedBarcode,
            externalError = saveError,
            onDismiss = { showCreate = false },
            onSave = { asset ->
                scope.launch {
                    try {
                        repository.saveAsset(asset)
                        saveError = null
                        showCreate = false
                    } catch (failure: Exception) {
                        File(context.filesDir, "labels/${asset.id}-qr.png").delete()
                        File(context.filesDir, "labels/${asset.id}-barcode.png").delete()
                        saveError = failure.localizedMessage ?: "Aktiv saqlanmadi. Kod boshqa texnikada ishlatilgan bo‘lishi mumkin."
                    }
                }
            }
        )
    }
}

@Composable
private fun AssetDialog(
    products: List<ProductEntity>,
    initialBarcode: String? = null,
    externalError: String? = null,
    onDismiss: () -> Unit,
    onSave: (IndividualAssetEntity) -> Unit
) {
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(products.firstOrNull()) }
    var serial by remember { mutableStateOf("") }
    var barcode by remember(initialBarcode) { mutableStateOf(initialBarcode.orEmpty()) }
    var condition by remember { mutableStateOf("GOOD") }
    var error by remember { mutableStateOf<String?>(null) }
    var scanOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Texnika aktivini qo‘shish") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    if (products.isEmpty()) {
                        Text("Avval mahsulotlarda alohida hisoblanadigan texnika turini yarating.")
                    } else {
                        Text("Mahsulot", fontWeight = FontWeight.SemiBold)
                        products.forEach { product ->
                            OutlinedButton(onClick = { selectedProduct = product }) {
                                Text("${if (selectedProduct?.id == product.id) "● " else ""}${product.name}")
                            }
                        }
                        OutlinedTextField(serial, { serial = it }, label = { Text("Zavod seriya raqami (ixtiyoriy)") }, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                barcode, { barcode = it }, label = { Text("Zavod shtrix-kodi") },
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            TextButton(onClick = { scanOpen = true }) { Text("Skan") }
                        }
                        OutlinedTextField(condition, { condition = it }, label = { Text("Holati") }, modifier = Modifier.fillMaxWidth())
                        Text("Inventar raqami, ichki seriya va QR avtomatik yaratiladi.", fontSize = 12.sp)
                        (externalError ?: error)?.let { Text(it, color = Color(0xFFFF777E)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selectedProduct != null,
                onClick = {
                    val product = selectedProduct ?: return@TextButton
                    val assetId = UUID.randomUUID().toString()
                    val inventory = "MO-${UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)}"
                    val serialValue = serial.trim().ifBlank {
                        "MO-SN-${UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)}"
                    }
                    val barcodeValue = barcode.trim().ifBlank { inventory }
                    val qrValue = "MO:$assetId"
                    val qrBitmap = createCodeBitmap(qrValue, BarcodeFormat.QR_CODE, 512, 512)
                    val barcodeBitmap = createCodeBitmap(barcodeValue, BarcodeFormat.CODE_128, 640, 180)
                    if (qrBitmap == null || barcodeBitmap == null) {
                        error = "QR yoki shtrix-kod yaratilmadi"
                        return@TextButton
                    }
                    try {
                        val folder = File(context.filesDir, "labels").apply { mkdirs() }
                        File(folder, "$assetId-qr.png").outputStream().use {
                            check(qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "QR rasm saqlanmadi" }
                        }
                        File(folder, "$assetId-barcode.png").outputStream().use {
                            check(barcodeBitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "Shtrix-kod rasm saqlanmadi" }
                        }
                        onSave(
                            IndividualAssetEntity(
                                id = assetId,
                                productId = product.id,
                                inventoryCode = inventory,
                                serialNumber = serialValue,
                                barcodeValue = barcodeValue,
                                qrValue = qrValue,
                                condition = condition.trim().ifBlank { "GOOD" },
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    } catch (failure: Exception) {
                        File(context.filesDir, "labels/$assetId-qr.png").delete()
                        File(context.filesDir, "labels/$assetId-barcode.png").delete()
                        error = failure.localizedMessage ?: "QR yoki shtrix-kod saqlanmadi"
                    }
                }
            ) { Text("Saqlash") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bekor qilish") } }
    )

    if (scanOpen) {
        CameraDialog(
            title = "Zavod shtrix-kodini o‘qish",
            scannerMode = true,
            onDismiss = { scanOpen = false },
            onBarcodeFound = {
                barcode = it
                scanOpen = false
            }
        )
    }
}

@Composable
private fun ScanScreen(repository: WarehouseRepository) {
    var cameraOpen by remember { mutableStateOf(false) }
    var createAsset by remember { mutableStateOf(false) }
    var addCode by remember { mutableStateOf<String?>(null) }
    var addError by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf<String?>(null) }
    var asset by remember { mutableStateOf<IndividualAssetEntity?>(null) }
    var notFound by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val products by repository.observeProducts().collectAsState(initial = emptyList())

    Column(
        Modifier.fillMaxSize().background(Color(0xFF090B12))
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("QR / shtrix-kod", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Text("Skanerlash qurilmaning o‘zida ishlaydi; kod internetga yuborilmaydi.", color = Color(0xFFB4BED2))
        Button(onClick = { cameraOpen = true }) { Text("Kamerani ochish") }
        code?.let { Text("O‘qilgan kod: $it", color = Color(0xFF9CB4FF)) }
        asset?.let {
            Text("Topildi: ${products.firstOrNull { p -> p.id == it.productId }?.name ?: "Texnika"}")
            Text("Inventar: ${it.inventoryCode} · Seriya: ${it.serialNumber}")
            Text("Holat: ${it.status}")
        }
        if (notFound) {
            Text("Kod bazada topilmadi. Uni yangi aktivga ulash mumkin.", color = Color(0xFFFFC66E))
            Button(onClick = { addCode = code; addError = null; createAsset = true }) { Text("Yangi texnikaga ulash") }
        }
    }

    if (cameraOpen) {
        CameraDialog(
            title = "QR yoki shtrix-kodni skanerlang",
            scannerMode = true,
            onDismiss = { cameraOpen = false },
            onBarcodeFound = { value ->
                cameraOpen = false
                code = value
                scope.launch {
                    asset = repository.findAssetByCode(value)
                    notFound = asset == null
                }
            }
        )
    }
    if (createAsset) {
        AssetDialog(
            products = products.filter { it.trackingType == "ASSET" },
            initialBarcode = addCode,
            externalError = addError,
            onDismiss = { createAsset = false },
            onSave = { value ->
                scope.launch {
                    try {
                        repository.saveAsset(value)
                        createAsset = false
                        notFound = false
                        asset = value
                        addError = null
                    } catch (failure: Exception) {
                        File(context.filesDir, "labels/${value.id}-qr.png").delete()
                        File(context.filesDir, "labels/${value.id}-barcode.png").delete()
                        addError = failure.localizedMessage ?: "Kod boshqa aktivda ishlatilgan bo‘lishi mumkin."
                    }
                }
            }
        )
    }
}

@Composable
private fun AuditScreen(repository: WarehouseRepository) {
    val entries by repository.observeAuditEntries().collectAsState(initial = emptyList())
    var verified by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(Color(0xFF090B12)).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
        Text("Audit tarixi", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Button(onClick = { scope.launch { verified = repository.verifyAuditChain() } }, modifier = Modifier.padding(vertical = 10.dp)) {
            Text("Zanjirni tekshirish")
        }
        verified?.let {
            Text(
                if (it) "Tekshiruv muvaffaqiyatli: yangi yozuvlar buzilmagan."
                else "Ogohlantirish: audit zanjirida o‘zgarish aniqlandi.",
                color = if (it) Color(0xFF67D6B2) else Color(0xFFFF777E)
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            items(entries, key = { it.id }) { row ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xCC1B2232))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("${row.action} · ${row.entityType}", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("${row.entityId} · ${Date(row.occurredAt)}", color = Color(0xFFB4BED2), fontSize = 12.sp)
                        Text("Hash: ${row.entryHash.take(20)}…", color = Color(0xFF8996B0), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun IssueScreen(repository: WarehouseRepository) {
    var employee by remember { mutableStateOf<EmployeeEntity?>(null) }
    var product by remember { mutableStateOf<ProductEntity?>(null) }
    var asset by remember { mutableStateOf<IndividualAssetEntity?>(null) }
    var quantity by remember { mutableStateOf("1") }
    var dueDays by remember { mutableStateOf("7") }
    var mustReturn by remember { mutableStateOf(true) }
    var condition by remember { mutableStateOf("GOOD") }
    var note by remember { mutableStateOf("") }
    var itemPhoto by remember { mutableStateOf<String?>(null) }
    var facePhoto by remember { mutableStateOf<String?>(null) }
    var signaturePath by remember { mutableStateOf<String?>(null) }
    var consent by remember { mutableStateOf(false) }
    var cameraTarget by remember { mutableStateOf<String?>(null) }
    var signatureDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val employees by repository.observeEmployees().collectAsState(initial = emptyList())
    val products by repository.observeProducts().collectAsState(initial = emptyList())
    val assets by repository.observeAssets().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(Color(0xFF090B12)).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
        Text("Buyum berish", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
            item { Text("Ishchi tanlang", color = Color(0xFFB4BED2)) }
            items(employees, key = { it.id }) { row ->
                ChoiceRow(row.fullName, employee?.id == row.id) { employee = row }
            }
            item { Text("Mahsulot tanlang", color = Color(0xFFB4BED2)) }
            items(products, key = { it.id }) { row ->
                ChoiceRow(row.name, product?.id == row.id) { product = row; asset = null }
            }
            if (product?.trackingType == "ASSET") {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Texnika aktivini tanlang", color = Color(0xFFB4BED2), modifier = Modifier.weight(1f))
                        TextButton(onClick = { cameraTarget = "scan" }) { Text("Skanerlash") }
                    }
                }
                items(assets.filter { it.productId == product?.id && it.status == "AVAILABLE" }, key = { it.id }) { row ->
                    ChoiceRow("${row.inventoryCode} · ${row.serialNumber}", asset?.id == row.id) { asset = row }
                }
            }
            item {
                if (product?.trackingType != "ASSET") {
                    OutlinedTextField(quantity, { quantity = it }, label = { Text("Miqdor") }, modifier = Modifier.fillMaxWidth())
                }
                Text("Berish turi", color = Color(0xFFB4BED2), modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { mustReturn = true }) { Text(if (mustReturn) "● Qaytariladi" else "Qaytariladi") }
                    OutlinedButton(onClick = { mustReturn = false }) { Text(if (!mustReturn) "● Qaytarilmaydi" else "Qaytarilmaydi") }
                }
                if (mustReturn) {
                    OutlinedTextField(dueDays, { dueDays = it }, label = { Text("Qaytarish muddati (kun)") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(condition, { condition = it }, label = { Text("Buyum holati") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Izoh") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { cameraTarget = "item" }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (itemPhoto == null) "Buyum suratini olish" else "Buyum surati tayyor ✓")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = { consent = it; if (!it) facePhoto = null })
                    Text("Ishchiga yuz surati dalil sifatida saqlanishi haqida aytildi va rozilik olindi.")
                }
                OutlinedButton(
                    enabled = consent,
                    onClick = { cameraTarget = "face" },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (facePhoto == null) "Old kamera: yuz suratini olish" else "Yuz surati tayyor ✓") }
                OutlinedButton(onClick = { signatureDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (signaturePath == null) "Elektron imzo chizish" else "Imzo tayyor ✓")
                }
                Button(
                    enabled = employee != null && product != null &&
                        (product?.trackingType != "ASSET" || asset != null) &&
                        itemPhoto != null && facePhoto != null && consent && signaturePath != null,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    onClick = {
                        val chosenEmployee = employee ?: return@Button
                        val chosenProduct = product ?: return@Button
                        val selected = asset
                        val dueAt = if (mustReturn) {
                            val days = dueDays.toLongOrNull()?.coerceIn(1, 3650) ?: 7
                            System.currentTimeMillis() + days * 86_400_000L
                        } else null
                        scope.launch {
                            val result = repository.issue(
                                WarehouseRepository.IssueRequest(
                                    employeeId = chosenEmployee.id,
                                    productId = chosenProduct.id,
                                    assetId = if (chosenProduct.trackingType == "ASSET") selected?.id else null,
                                    quantityMilli = ((quantity.replace(',', '.').toDoubleOrNull() ?: 0.0) * 1000).toLong(),
                                    mustReturn = mustReturn,
                                    dueAt = dueAt,
                                    condition = condition.trim().ifBlank { "GOOD" },
                                    note = note.trim().ifBlank { null },
                                    itemPhotoPath = itemPhoto,
                                    facePhotoPath = facePhoto,
                                    signaturePath = signaturePath,
                                    facePhotoConsent = consent
                                )
                            )
                            message = result.fold(
                                { "Operatsiya saqlandi: ${it.take(8)}" },
                                { it.message ?: "Operatsiya saqlanmadi" }
                            )
                        }
                    }
                ) { Text("Berishni tasdiqlash") }
                message?.let { Text(it, color = Color(0xFF67D6B2)) }
            }
        }
    }

    cameraTarget?.let { target ->
        CameraDialog(
            title = if (target == "scan") "Texnika kodini skanerlang" else if (target == "face") "Yuz suratini tasdiqlash" else "Buyum suratini olish",
            scannerMode = target == "scan",
            frontCamera = target == "face",
            onDismiss = { cameraTarget = null },
            onPhotoSaved = { path ->
                if (target == "face") facePhoto = path else itemPhoto = path
                cameraTarget = null
            },
            onBarcodeFound = { scanned ->
                scope.launch {
                    asset = repository.findAssetByCode(scanned)
                    product = products.firstOrNull { it.id == asset?.productId }
                    if (asset == null) message = "Skanerlangan texnika bazada topilmadi: $scanned"
                    cameraTarget = null
                }
            }
        )
    }

    if (signatureDialog) {
        SignatureDialog(
            onDismiss = { signatureDialog = false },
            onSave = { signaturePath = it; signatureDialog = false }
        )
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xCC465C9A) else Color(0xCC1B2232))
    ) {
        Text(label, color = Color.White, modifier = Modifier.fillMaxWidth().padding(12.dp))
    }
}

@Composable
private fun SignatureDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val context = LocalContext.current
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ishchi imzosi") },
        text = {
            Column {
                Canvas(
                    Modifier.fillMaxWidth().height(210.dp)
                        .background(Color.White, RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { point -> strokes = strokes + listOf(listOf(point)) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val last = strokes.lastOrNull().orEmpty()
                                    if (last.isNotEmpty()) strokes = strokes.dropLast(1) + listOf(last + change.position)
                                }
                            )
                        }
                ) {
                    canvasSize = IntSize(size.width.toInt(), size.height.toInt())
                    strokes.forEach { stroke ->
                        if (stroke.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke.first().x, stroke.first().y)
                                stroke.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path, Color.Black, style = Stroke(width = 4f))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { strokes = emptyList() }) { Text("Tozalash") }
                }
                error?.let { Text(it, color = Color(0xFFFF777E)) }
            }
        },
        confirmButton = {
            TextButton(enabled = strokes.any { it.size > 1 }, onClick = {
                try {
                    val width = canvasSize.width.coerceAtLeast(1)
                    val height = canvasSize.height.coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(bitmap)
                    canvas.drawColor(AndroidColor.WHITE)
                    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.BLACK
                        strokeWidth = 4f
                        style = AndroidPaint.Style.STROKE
                        strokeCap = AndroidPaint.Cap.ROUND
                        strokeJoin = AndroidPaint.Join.ROUND
                    }
                    strokes.forEach { points ->
                        if (points.size > 1) {
                            val path = AndroidPath().apply {
                                moveTo(points.first().x, points.first().y)
                                points.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            canvas.drawPath(path, paint)
                        }
                    }
                    val folder = File(context.filesDir, "signatures").apply { mkdirs() }
                    val file = File(folder, "signature-${UUID.randomUUID()}.png")
                    file.outputStream().use {
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "Imzo PNG qilib saqlanmadi" }
                    }
                    onSave(file.absolutePath)
                } catch (failure: Exception) {
                    error = failure.localizedMessage ?: "Imzo fayli saqlanmadi"
                }
            }) { Text("Imzoni saqlash") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bekor qilish") } }
    )
}

@Composable
private fun ReturnsScreen(repository: WarehouseRepository) {
    val openReturns by repository.observeOpenReturns().collectAsState(initial = emptyList())
    var selected by remember { mutableStateOf<OpenReturnRow?>(null) }
    var quantity by remember { mutableStateOf("1") }
    var condition by remember { mutableStateOf("GOOD") }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(Color(0xFF090B12)).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)) {
        Text("Qaytarish", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).padding(top = 10.dp)) {
            items(openReturns, key = { it.itemId }) { row ->
                val overdue = row.dueAt?.let { it < System.currentTimeMillis() } == true
                Card(onClick = { selected = row; quantity = formatMilli(row.outstandingQuantityMilli) }, colors = CardDefaults.cardColors(containerColor = Color(0xCC1B2232))) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("${row.employeeName} · ${row.productName}", color = Color.White)
                        Text(if (row.assetId == null) "Qoldiq: ${formatMilli(row.outstandingQuantityMilli)}" else "Donalab texnika", color = Color(0xFFB4BED2))
                        Text(if (overdue) "Muddati o‘tgan" else row.dueAt?.let { "Muddat: ${Date(it)}" } ?: "Muddat belgilanmagan", color = if (overdue) Color(0xFFFF777E) else Color(0xFF67D6B2), fontSize = 12.sp)
                    }
                }
            }
        }
        message?.let { Text(it, color = Color(0xFF67D6B2)) }
    }
    selected?.let { row ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("Buyumni qaytarish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (row.assetId == null) OutlinedTextField(quantity, { quantity = it }, label = { Text("Miqdor") })
                    OutlinedTextField(condition, { condition = it }, label = { Text("Holati") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val qMilli = if (row.assetId == null) ((quantity.replace(',', '.').toDoubleOrNull() ?: 0.0) * 1000).toLong() else row.outstandingQuantityMilli
                    scope.launch {
                        val result = repository.returnQuantity(row.itemId, qMilli, condition, null)
                        message = result.fold({ "Qaytarish saqlandi" }, { it.message ?: "Qaytarilmadi" })
                        selected = null
                    }
                }) { Text("Tasdiqlash") }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Bekor qilish") } }
        )
    }
}

private fun createCodeBitmap(value: String, format: BarcodeFormat, width: Int, height: Int): Bitmap? =
    runCatching {
        val matrix = MultiFormatWriter().encode(value, format, width, height)
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until width) for (y in 0 until height) {
                setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
    }.getOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductsScreen(repository: WarehouseRepository) {
    var query by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<ProductEntity?>(null) }
    val scope = rememberCoroutineScope()
    val products by (
        if (query.isBlank()) repository.observeProducts()
        else repository.searchProducts(query)
        ).collectAsState(initial = emptyList())

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF090B12))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mahsulotlar", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Button(onClick = { editing = null; showDialog = true }) {
                Text("+ Qo‘shish")
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Nom, brend, model yoki ID") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            singleLine = true
        )

        if (products.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (query.isBlank()) "Hozircha mahsulot yo‘q"
                    else "Mos mahsulot topilmadi",
                    color = Color(0xFF9CA6BC)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xCC1B2232)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(product.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AssistChip(onClick = {}, label = { Text(if (product.trackingType == "ASSET") "Texnika" else "Miqdor") })
                                if (product.brand != null) AssistChip(onClick = {}, label = { Text(product.brand!!) })
                                if (product.model != null) AssistChip(onClick = {}, label = { Text(product.model!!) })
                            }
                            Text(
                                if (product.trackingType == "QUANTITY")
                                    "Miqdor: ${formatMilli(product.stockQuantityMilli)} ${product.unit}"
                                else "Alohida inventar yozuvlari",
                                color = Color(0xFFB4BED2),
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Row(Modifier.padding(top = 8.dp)) {
                                OutlinedButton(onClick = { editing = product; showDialog = true }) {
                                    Text("Tahrirlash")
                                }
                                OutlinedButton(
                                    onClick = { deleteCandidate = product },
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text("O‘chirish")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ProductDialog(
            product = editing,
            onDismiss = { showDialog = false },
            onSave = { value ->
                scope.launch {
                    repository.saveProduct(value)
                    showDialog = false
                }
            }
        )
    }

    deleteCandidate?.let { product ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Mahsulotni o‘chirish") },
            text = { Text("“${product.name}” operatsiya yoki texnika yozuvi bilan bog‘lanmagan bo‘lsa o‘chiriladi.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.deleteProduct(product)
                        deleteCandidate = null
                    }
                }) { Text("O‘chirish") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
private fun ProductDialog(
    product: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    var name by remember(product) { mutableStateOf(product?.name.orEmpty()) }
    var brand by remember(product) { mutableStateOf(product?.brand.orEmpty()) }
    var model by remember(product) { mutableStateOf(product?.model.orEmpty()) }
    var unit by remember(product) { mutableStateOf(product?.unit ?: "dona") }
    var quantity by remember(product) {
        mutableStateOf(product?.let { formatMilli(it.stockQuantityMilli) } ?: "0")
    }
    var location by remember(product) { mutableStateOf(product?.location.orEmpty()) }
    var note by remember(product) { mutableStateOf(product?.note.orEmpty()) }
    var trackingType by remember(product) { mutableStateOf(product?.trackingType ?: "QUANTITY") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (product == null) "Yangi mahsulot" else "Mahsulotni tahrirlash") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(name, { name = it }, label = { Text("Nomi *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(brand, { brand = it }, label = { Text("Brend") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(model, { model = it }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { trackingType = "QUANTITY" },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (trackingType == "QUANTITY") "• Miqdor" else "Miqdor") }
                        OutlinedButton(
                            onClick = { trackingType = "ASSET" },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (trackingType == "ASSET") "• Texnika" else "Texnika") }
                    }
                }
                item {
                    if (trackingType == "QUANTITY") {
                        OutlinedTextField(quantity, { quantity = it }, label = { Text("Boshlang‘ich miqdor") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(unit, { unit = it }, label = { Text("O‘lchov birligi") }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(location, { location = it }, label = { Text("Xona / javon") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Izoh") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val quantityMilli = ((quantity.replace(',', '.').toDoubleOrNull() ?: 0.0) * 1000).toLong()
                    onSave(
                        ProductEntity(
                            id = product?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            trackingType = trackingType,
                            brand = brand.trim().ifBlank { null },
                            model = model.trim().ifBlank { null },
                            stockQuantityMilli = if (trackingType == "QUANTITY") quantityMilli else 0,
                            unit = unit.trim().ifBlank { "dona" },
                            location = location.trim().ifBlank { null },
                            note = note.trim().ifBlank { null },
                            createdAt = product?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Saqlash") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bekor qilish") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmployeesScreen(repository: WarehouseRepository) {
    var query by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EmployeeEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<EmployeeEntity?>(null) }
    val scope = rememberCoroutineScope()
    val employees by (
        if (query.isBlank()) repository.observeEmployees()
        else repository.searchEmployees(query)
        ).collectAsState(initial = emptyList())

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF090B12))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ishchilar", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Button(onClick = { editing = null; showDialog = true }) { Text("+ Qo‘shish") }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Ism, telefon yoki lavozim") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            singleLine = true
        )
        if (employees.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (query.isBlank()) "Hozircha ishchi yo‘q" else "Mos ishchi topilmadi", color = Color(0xFF9CA6BC))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(employees, key = { it.id }) { employee ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xCC1B2232)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(employee.fullName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (employee.position != null) AssistChip(onClick = {}, label = { Text(employee.position!!) })
                                if (employee.phone != null) AssistChip(onClick = {}, label = { Text(employee.phone!!) })
                            }
                            if (!employee.note.isNullOrBlank()) {
                                Text(employee.note!!, color = Color(0xFFB4BED2), modifier = Modifier.padding(top = 8.dp))
                            }
                            Row(Modifier.padding(top = 8.dp)) {
                                OutlinedButton(onClick = { editing = employee; showDialog = true }) { Text("Tahrirlash") }
                                OutlinedButton(onClick = { deleteCandidate = employee }, modifier = Modifier.padding(start = 8.dp)) {
                                    Text("Arxivlash")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        EmployeeDialog(
            employee = editing,
            onDismiss = { showDialog = false },
            onSave = { value ->
                scope.launch {
                    repository.saveEmployee(value)
                    showDialog = false
                }
            }
        )
    }

    deleteCandidate?.let { employee ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Ishchini arxivlash") },
            text = { Text("Operatsiya tarixi saqlanadi; profil faol ishchilar ro‘yxatidan olib tashlanadi.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.deleteEmployee(employee)
                        deleteCandidate = null
                    }
                }) { Text("Arxivlash") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Bekor qilish") } }
        )
    }
}

@Composable
private fun EmployeeDialog(
    employee: EmployeeEntity?,
    onDismiss: () -> Unit,
    onSave: (EmployeeEntity) -> Unit
) {
    var fullName by remember(employee) { mutableStateOf(employee?.fullName.orEmpty()) }
    var phone by remember(employee) { mutableStateOf(employee?.phone.orEmpty()) }
    var position by remember(employee) { mutableStateOf(employee?.position.orEmpty()) }
    var note by remember(employee) { mutableStateOf(employee?.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (employee == null) "Yangi ishchi" else "Ishchini tahrirlash") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(fullName, { fullName = it }, label = { Text("Ism-familiyasi *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Telefon") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(position, { position = it }, label = { Text("Lavozim") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Izoh") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = fullName.isNotBlank(),
                onClick = {
                    onSave(
                        EmployeeEntity(
                            id = employee?.id ?: UUID.randomUUID().toString(),
                            fullName = fullName.trim(),
                            phone = phone.trim().ifBlank { null },
                            position = position.trim().ifBlank { null },
                            note = note.trim().ifBlank { null },
                            startedAt = employee?.startedAt,
                            isArchived = employee?.isArchived ?: false,
                            createdAt = employee?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Saqlash") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bekor qilish") } }
    )
}

@Composable
private fun DashboardScreen(
    stats: DashboardStats,
    recentTransactions: List<TransactionEntity>
) {
    val cards = listOf(
        StatCardData("Mahsulot turlari", stats.productCount.toString(), "Katalogdagi yozuvlar", Color(0xFF8CA6FF)),
        StatCardData("Jami texnika", stats.assetCount.toString(), "Alohida hisobdagi aktivlar", Color(0xFFB29AFF)),
        StatCardData("Omborda mavjud", stats.availableAssetCount.toString(), "Texnika dona", Color(0xFF67D6B2)),
        StatCardData("Ishchilarda", stats.assignedAssetCount.toString(), "Biriktirilgan texnika", Color(0xFFFFC66E)),
        StatCardData("Materiallar", formatMilli(stats.materialQuantityMilli), "Jami miqdor", Color(0xFF73C8FF)),
        StatCardData("Faol ishchilar", stats.activeEmployees.toString(), "Arxivlanmagan", Color(0xFFEE91C4)),
        StatCardData("Muddati o‘tgan", stats.overdueItems.toString(), "Qaytarilishi kerak", Color(0xFFFF777E))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF11182B), Color(0xFF090B12), Color(0xFF101523))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(22.dp))
            Text(
                text = "MENING OMBORIM",
                color = Color(0xFF9CB4FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = "Bosh sahifa",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 7.dp)
            )
            Text(
                text = "Ombor holati qurilmadagi bazadan olinadi",
                color = Color(0xFF9CA6BC),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 155.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(cards) { card ->
                    StatCard(card)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    RecentOperationsCard(recentTransactions)
                }
            }
        }
    }
}

@Composable
private fun StatCard(data: StatCardData) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xAA1D2433)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .height(8.dp)
                        .background(data.tint, RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp)
                )
                Text(
                    text = data.title,
                    color = Color(0xFFD7DDF0),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Text(
                text = data.value,
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 14.dp)
            )
            Text(
                text = data.subtitle,
                color = Color(0xFF929DB3),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

@Composable
private fun RecentOperationsCard(transactions: List<TransactionEntity>) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xAA1D2433)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = "Oxirgi operatsiyalar",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (transactions.isEmpty()) {
                Text(
                    text = "Hozircha operatsiyalar yo‘q",
                    color = Color(0xFF9CA6BC),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 9.dp)
                )
            } else {
                transactions.forEach { transaction ->
                    Text(
                        text = "${transaction.type} · ${dateFormat.format(Date(transaction.occurredAt))}",
                        color = Color(0xFFD7DDF0),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }
    }
}

private data class StatCardData(
    val title: String,
    val value: String,
    val subtitle: String,
    val tint: Color
)

private fun formatMilli(value: Long): String =
    String.format(Locale.getDefault(), "%.3f", value / 1000.0)
