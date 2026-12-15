package com.smartsolar.app.ui.screens.client

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.calculator.SolarSystemCalculator
import com.smartsolar.app.domain.model.CalculatorInputMode
import com.smartsolar.app.domain.model.SavedSolarDesign
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.StatusPill
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarAmberSoft
import com.smartsolar.app.ui.theme.SolarBackground
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarRedError
import com.smartsolar.app.ui.theme.SolarTextPrimary
import com.smartsolar.app.ui.theme.SolarTextSecondary
import com.smartsolar.app.ui.theme.SolarWhite
import com.smartsolar.app.ui.viewmodel.ClientViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolarCalculatorScreen(
    session: UserSession = UserSession(userId = 1L, token = "guest_compat"),
    clientViewModel: ClientViewModel,
    onRequestInstallationWithDesign: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    onRequireAuth: () -> Unit = {}
) {
    val calculatorMode by clientViewModel.calculatorMode.collectAsState()
    val batchDrafts by clientViewModel.batchDrafts.collectAsState()
    val directConsumptionText by clientViewModel.directConsumptionText.collectAsState()
    val directInputIsMonthly by clientViewModel.directInputIsMonthly.collectAsState()
    val directPeakLoadWattsText by clientViewModel.directPeakLoadWattsText.collectAsState()
    val appliances by clientViewModel.appliances.collectAsState()
    val assumptions by clientViewModel.assumptions.collectAsState()
    val result by clientViewModel.designResult.collectAsState()
    val saveState by clientViewModel.saveDesignState.collectAsState()
    val savedDesignsState by clientViewModel.savedDesignsState.collectAsState()
    val deleteDesignState by clientViewModel.deleteDesignState.collectAsState()
    val editingSolarDesign by clientViewModel.editingSolarDesign.collectAsState()
    val updateDesignState by clientViewModel.updateDesignState.collectAsState()

    var designTitle by rememberSaveable { mutableStateOf("تصميم منظومة المنزل") }
    var showAssumptionsEditor by rememberSaveable { mutableStateOf(false) }
    var inspectedDesign by remember { mutableStateOf<SavedSolarDesign?>(null) }
    var pendingDeleteDesign by remember { mutableStateOf<SavedSolarDesign?>(null) }
    var editingMetadataDesign by remember { mutableStateOf<SavedSolarDesign?>(null) }

    LaunchedEffect(editingSolarDesign?.id) {
        editingSolarDesign?.let { active ->
            designTitle = active.title
        }
    }

    LaunchedEffect(updateDesignState) {
        if (updateDesignState is NetworkResult.Success && editingMetadataDesign != null) {
            editingMetadataDesign = null
        }
    }

    LaunchedEffect(session.isAuthenticated) {
        if (session.isAuthenticated && session.token != "guest_compat") {
            clientViewModel.loadSavedSolarDesigns()
        }
    }

    var sunHoursInput by rememberSaveable(assumptions.peakSunHours) { mutableStateOf(assumptions.peakSunHours.toString()) }
    var efficiencyPctInput by rememberSaveable(assumptions.systemEfficiency) { mutableStateOf((assumptions.systemEfficiency * 100).toInt().toString()) }
    var dodPctInput by rememberSaveable(assumptions.batteryDepthOfDischarge) { mutableStateOf((assumptions.batteryDepthOfDischarge * 100).toInt().toString()) }
    var panelWattsInput by rememberSaveable(assumptions.singlePanelWatts) { mutableStateOf(assumptions.singlePanelWatts.toString()) }
    var panelCostYerInput by rememberSaveable(assumptions.panelUnitCostYer) { mutableStateOf(assumptions.panelUnitCostYer.toInt().toString()) }
    var batteryCostYerInput by rememberSaveable(assumptions.batteryUnitCostYer) { mutableStateOf(assumptions.batteryUnitCostYer.toInt().toString()) }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(
                title = "حاسبة المنظومة الشمسية",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header art
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_solar_calculator_art),
                            contentDescription = "حاسبة الطاقة الشمسية",
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "حساب الأحمال وتصميم المنظومة",
                                style = MaterialTheme.typography.titleMedium,
                                color = SolarTextPrimary
                            )
                            Text(
                                text = "أدخل جميع أجهزتك دفعة واحدة أو أدخل إجمالي الاستهلاك مباشرة ليتم حساب مكونات المنظومة تلقائياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextSecondary
                            )
                        }
                    }
                }

                // Mode Switcher Card
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("طريقة حساب الاستهلاك", style = MaterialTheme.typography.titleSmall, color = SolarTextPrimary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = calculatorMode == CalculatorInputMode.APPLIANCES_BATCH,
                                onClick = { clientViewModel.setCalculatorMode(CalculatorInputMode.APPLIANCES_BATCH) },
                                label = { Text("إدخال الأجهزة دفعة واحدة") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("calc_mode_batch"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite,
                                    selectedLeadingIconColor = SolarWhite
                                )
                            )
                            FilterChip(
                                selected = calculatorMode == CalculatorInputMode.DIRECT_TOTAL_CONSUMPTION,
                                onClick = { clientViewModel.setCalculatorMode(CalculatorInputMode.DIRECT_TOTAL_CONSUMPTION) },
                                label = { Text("إدخال الاستهلاك الكامل") },
                                leadingIcon = {
                                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("calc_mode_direct"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite,
                                    selectedLeadingIconColor = SolarWhite
                                )
                            )
                        }
                    }
                }

                if (calculatorMode == CalculatorInputMode.APPLIANCES_BATCH) {
                    // Batch Appliances Editor Card
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("قائمة الأجهزة الكهربائية", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "المحتسبة: ${appliances.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SolarGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "أضف أو عدّل جميع الأجهزة معاً وسيتحدث الحساب الهندسي مباشرة تلقائياً:",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextSecondary
                            )

                            // Quick helper presets to add a preset appliance row directly
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    Triple("ثلاجة", "180", "12"),
                                    Triple("مكيف انفرتر", "1200", "6"),
                                    Triple("إنارة LED", "15", "8"),
                                    Triple("تلفاز", "120", "5"),
                                    Triple("غسالة", "500", "2")
                                ).forEach { (name, watts, hrs) ->
                                    AssistChip(
                                        onClick = { clientViewModel.addPresetApplianceRow(name, watts, hrs) },
                                        label = { Text("+ $name", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            batchDrafts.forEachIndexed { index, row ->
                                val matchingComputed = appliances.firstOrNull { it.id == row.id }
                                Surface(
                                    color = SolarBackground,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "جهاز ${index + 1}" + if (matchingComputed != null) {
                                                    " • ${"%.2f".format(matchingComputed.dailyWattHours / 1000.0)} kWh/يوم"
                                                } else {
                                                    ""
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (matchingComputed != null) SolarGreenDark else SolarTextSecondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = { clientViewModel.removeBatchRow(row.id) },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("calc_remove_row_$index")
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "حذف الصف",
                                                    tint = SolarRedError,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = row.name,
                                            onValueChange = { clientViewModel.updateBatchRow(row.id, name = it) },
                                            label = { Text("اسم الجهاز الكهربائي") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag(if (index == 0) "calc_device_name_input" else "calc_device_name_input_$index")
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = row.wattsText,
                                                onValueChange = { clientViewModel.updateBatchRow(row.id, wattsText = it) },
                                                label = { Text("القدرة (واط)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag(if (index == 0) "calc_watts_input" else "calc_watts_input_$index")
                                            )
                                            OutlinedTextField(
                                                value = row.quantityText,
                                                onValueChange = { clientViewModel.updateBatchRow(row.id, quantityText = it) },
                                                label = { Text("العدد") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(0.7f)
                                                    .testTag(if (index == 0) "calc_qty_input" else "calc_qty_input_$index")
                                            )
                                            OutlinedTextField(
                                                value = row.hoursText,
                                                onValueChange = { clientViewModel.updateBatchRow(row.id, hoursText = it) },
                                                label = { Text("ساعات/يوم") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag(if (index == 0) "calc_hours_input" else "calc_hours_input_$index")
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { clientViewModel.addBatchRow() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("calc_add_appliance_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إضافة جهاز آخر")
                                }
                                if (batchDrafts.size > 1 || batchDrafts.any { it.name.isNotBlank() || it.wattsText.isNotBlank() || it.hoursText.isNotBlank() }) {
                                    TextButton(
                                        onClick = { clientViewModel.clearAllBatchRows() },
                                        modifier = Modifier.testTag("calc_clear_rows_button")
                                    ) {
                                        Text("مسح الكل", color = SolarRedError)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Direct Total Consumption Mode
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("حساب مباشر من إجمالي الاستهلاك", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "أدخل استهلاكك الكهربائي الكلي مباشرة ليقوم النظام بحساب الألواح والبطاريات والانفرتر تلقائياً دون الحاجة لإدخال كل جهاز.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextSecondary
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !directInputIsMonthly,
                                    onClick = { clientViewModel.updateDirectConsumption(isMonthly = false) },
                                    label = { Text("استهلاك يومي (kWh)") },
                                    modifier = Modifier.testTag("calc_direct_daily_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SolarGreenPrimary,
                                        selectedLabelColor = SolarWhite
                                    )
                                )
                                FilterChip(
                                    selected = directInputIsMonthly,
                                    onClick = { clientViewModel.updateDirectConsumption(isMonthly = true) },
                                    label = { Text("استهلاك شهري (kWh)") },
                                    modifier = Modifier.testTag("calc_direct_monthly_chip"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SolarGreenPrimary,
                                        selectedLabelColor = SolarWhite
                                    )
                                )
                            }

                            OutlinedTextField(
                                value = directConsumptionText,
                                onValueChange = { clientViewModel.updateDirectConsumption(consumptionText = it) },
                                label = {
                                    Text(if (directInputIsMonthly) "إجمالي الاستهلاك الشهري (kWh)" else "إجمالي الاستهلاك اليومي (kWh)")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_direct_kwh_input")
                            )

                            val parsedConsumption = YemenLocaleUtils.normalizeDigits(directConsumptionText).trim().toDoubleOrNull() ?: 0.0
                            if (directInputIsMonthly && parsedConsumption > 0.0) {
                                Text(
                                    text = "يعادل ${"%.2f".format(parsedConsumption / 30.0)} كيلوواط/ساعة يومياً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolarGreenDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            OutlinedTextField(
                                value = directPeakLoadWattsText,
                                onValueChange = { clientViewModel.updateDirectConsumption(peakLoadWattsText = it) },
                                label = { Text("أقصى حمل لحظي (واط - اختياري)") },
                                supportingText = { Text("إذا تُرك فارغاً يتم تقديره تلقائياً من الاستهلاك الكلي.") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_direct_peak_watts_input")
                            )
                        }
                    }
                }

                // Engineering Assumptions Card
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("الافتراضات الهندسية للحساب", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = { showAssumptionsEditor = !showAssumptionsEditor },
                                modifier = Modifier.testTag("calc_toggle_assumptions")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (showAssumptionsEditor) "إغلاق" else "تعديل")
                            }
                        }
                        Text(
                            text = SolarSystemCalculator.buildAssumptionsSummary(assumptions),
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarTextSecondary
                        )

                        if (showAssumptionsEditor) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sunHoursInput,
                                    onValueChange = { sunHoursInput = it },
                                    label = { Text("ساعات الشمس") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = efficiencyPctInput,
                                    onValueChange = { efficiencyPctInput = it },
                                    label = { Text("كفاءة النظام %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = dodPctInput,
                                    onValueChange = { dodPctInput = it },
                                    label = { Text("عمق التفريغ DoD %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = panelWattsInput,
                                    onValueChange = { panelWattsInput = it },
                                    label = { Text("قدرة اللوح (W)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = panelCostYerInput,
                                    onValueChange = { panelCostYerInput = it },
                                    label = { Text("سعر اللوح التقديري (ر.ي)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = batteryCostYerInput,
                                    onValueChange = { batteryCostYerInput = it },
                                    label = { Text("سعر البطارية التقديري (ر.ي)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    val sh = sunHoursInput.toDoubleOrNull() ?: assumptions.peakSunHours
                                    val eff = ((efficiencyPctInput.toDoubleOrNull() ?: 78.0) / 100.0).coerceIn(0.4, 0.98)
                                    val dod = ((dodPctInput.toDoubleOrNull() ?: 80.0) / 100.0).coerceIn(0.2, 0.95)
                                    val pw = panelWattsInput.toIntOrNull() ?: assumptions.singlePanelWatts
                                    val pc = panelCostYerInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: assumptions.panelUnitCostYer
                                    val bc = batteryCostYerInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: assumptions.batteryUnitCostYer
                                    clientViewModel.updateAssumptions(
                                        assumptions.copy(
                                            peakSunHours = sh,
                                            systemEfficiency = eff,
                                            batteryDepthOfDischarge = dod,
                                            singlePanelWatts = pw,
                                            panelUnitCostYer = pc,
                                            batteryUnitCostYer = bc
                                        )
                                    )
                                    showAssumptionsEditor = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenDark)
                            ) {
                                Text("تطبيق الافتراضات")
                            }
                        }
                    }
                }

                // Calculated Output Dashboard
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("النتائج الهندسية التقديرية", style = MaterialTheme.typography.titleMedium)

                        CalcMetricRow("إجمالي الأحمال اللحظية", "${result.totalLoadWatts.toInt()} واط")
                        if (result.peakLoadEstimated && result.totalLoadWatts > 0.0) {
                            Text(
                                text = "* تم تقدير الحمل اللحظي تلقائياً من إجمالي الاستهلاك المُدخل.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarTextSecondary
                            )
                        }
                        CalcMetricRow("الاستهلاك اليومي", "${"%.2f".format(result.dailyConsumptionKwh)} كيلوواط/ساعة")
                        CalcMetricRow("قدرة المنظومة الشمسية المقترحة", "${"%.2f".format(result.recommendedSystemKwp)} kWp")
                        CalcMetricRow("عدد الألواح الشمسية", "${result.panelCount} لوح (قدرة اللوح ${result.panelWattage}W)")
                        CalcMetricRow(
                            "سعة البطاريات المقترحة",
                            "${"%.2f".format(result.requiredBatteryCapacityWh / 1000.0)} kWh (${result.requiredBatteryAhAtSystemVoltage.toInt()}Ah @ ${result.assumptions.systemVoltage}V)"
                        )
                        CalcMetricRow("عدد البطاريات المقترح", "${result.batteryCount} بطارية (${result.singleBatterySpecLabel})")
                        CalcMetricRow("قدرة الانفرتر المناسبة", "${result.recommendedInverterWatts} واط")
                        CalcMetricRow(
                            "تكلفة تقديرية استرشادية (ر.ي)",
                            YemenLocaleUtils.formatYer(result.estimatedTotalCostYer)
                        )

                        // Mandatory Engineering Non-Guarantee Disclaimer
                        Surface(
                            color = SolarAmberSoft,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = SolarAmberAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تنبيه هندسي: هذه الأرقام والتكلفة التقديرية استرشادية مبنية على الافتراضات الموضحة أعلاه، ولا تُعد مواصفات نهائية مضمونة إلا بعد المعاينة الهندسية الميدانية لموقع التركيب.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolarTextPrimary
                                )
                            }
                        }

                        HorizontalDivider(color = SolarBorderLight)

                        OutlinedTextField(
                            value = designTitle,
                            onValueChange = {
                                designTitle = it
                                clientViewModel.clearSaveDesignState()
                                clientViewModel.clearUpdateDesignState()
                            },
                            label = { Text("اسم التصميم للحفظ") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("calc_design_title_input")
                        )

                        editingSolarDesign?.let { activeDesign ->
                            Surface(
                                color = SolarGreenLight,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "قيد التعديل: ${activeDesign.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SolarGreenDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { clientViewModel.clearEditingSolarDesign() },
                                        modifier = Modifier.testTag("calc_cancel_active_edit_button")
                                    ) {
                                        Text("إلغاء التعديل", color = SolarRedError)
                                    }
                                }
                            }
                        }

                        when (val sState = saveState) {
                            is NetworkResult.Success -> InlineResultBanner(message = sState.message, isSuccess = true)
                            is NetworkResult.Error -> InlineResultBanner(message = sState.arabicMessage, isSuccess = false)
                            else -> Unit
                        }

                        if (editingMetadataDesign == null) {
                            when (val uState = updateDesignState) {
                                is NetworkResult.Success -> InlineResultBanner(message = uState.message, isSuccess = true)
                                is NetworkResult.Error -> InlineResultBanner(message = uState.arabicMessage, isSuccess = false)
                                else -> Unit
                            }
                        }

                        val isSaving = saveState is NetworkResult.Loading
                        val isUpdating = updateDesignState is NetworkResult.Loading
                        if (editingSolarDesign != null && session.isAuthenticated) {
                            Button(
                                onClick = {
                                    clientViewModel.updateSavedSolarDesignFromCalculator(
                                        designId = editingSolarDesign!!.id,
                                        title = designTitle
                                    )
                                },
                                enabled = !isUpdating && !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("calc_update_active_design_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarAmberAccent)
                            ) {
                                if (isUpdating) {
                                    CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("حفظ التعديلات على التصميم")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (!session.isAuthenticated) {
                                        onRequireAuth()
                                    } else {
                                        clientViewModel.saveSolarDesign(designTitle)
                                    }
                                },
                                enabled = !isSaving && !isUpdating,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calc_save_design_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        when {
                                            !session.isAuthenticated -> "سجّل للحفظ"
                                            editingSolarDesign != null -> "حفظ كتصميم جديد"
                                            else -> "حفظ التصميم"
                                        }
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    clientViewModel.prepareInstallationFromCalculator()
                                    onRequestInstallationWithDesign()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calc_request_install_button")
                            ) {
                                Icon(Icons.Default.Construction, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("طلب تركيب")
                            }
                        }
                    }
                }

                // Saved Solar Designs from solar_designs.php
                SolarCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_saved_designs_section")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bookmarks, contentDescription = null, tint = SolarGreenDark)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "التصاميم المحفوظة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SolarTextPrimary
                                )
                            }
                            if (session.isAuthenticated) {
                                IconButton(
                                    onClick = { clientViewModel.loadSavedSolarDesigns() },
                                    modifier = Modifier.testTag("calc_refresh_saved_designs")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "تحديث التصاميم المحفوظة", tint = SolarGreenDark)
                                }
                            }
                        }

                        when (val delState = deleteDesignState) {
                            is NetworkResult.Success -> InlineResultBanner(delState.message, isSuccess = true)
                            is NetworkResult.Error -> InlineResultBanner(delState.arabicMessage, isSuccess = false)
                            else -> Unit
                        }

                        if (!session.isAuthenticated) {
                            Text(
                                text = "سجّل الدخول لحفظ تصاميمك على الخادم واستعراض التصاميم السابقة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextSecondary
                            )
                            OutlinedButton(
                                onClick = onRequireAuth,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("تسجيل الدخول لعرض التصاميم")
                            }
                        } else {
                            when (val listState = savedDesignsState) {
                                null -> {
                                    OutlinedButton(
                                        onClick = { clientViewModel.loadSavedSolarDesigns() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("تحميل التصاميم المحفوظة")
                                    }
                                }
                                NetworkResult.Loading -> LoadingStateView("جاري جلب التصاميم المحفوظة...")
                                is NetworkResult.Error -> {
                                    InlineResultBanner(message = listState.arabicMessage, isSuccess = false)
                                    OutlinedButton(
                                        onClick = { clientViewModel.loadSavedSolarDesigns() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("إعادة المحاولة")
                                    }
                                }
                                is NetworkResult.Success -> {
                                    if (listState.data.isEmpty()) {
                                        Text(
                                            text = "لا توجد تصاميم محفوظة حتى الآن. احسب منظومتك واضغط \"حفظ التصميم\" لإضافتها هنا.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SolarTextSecondary
                                        )
                                    } else {
                                        listState.data.forEach { saved ->
                                            Surface(
                                                onClick = { inspectedDesign = saved },
                                                color = SolarGreenLight.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("calc_saved_design_card_${saved.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = saved.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = SolarTextPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = "${"%.2f".format(saved.systemKwp)} kWp",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = SolarGreenDark,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            IconButton(
                                                                onClick = { pendingDeleteDesign = saved },
                                                                modifier = Modifier
                                                                    .size(36.dp)
                                                                    .testTag("calc_delete_design_${saved.id}")
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Delete,
                                                                    contentDescription = "حذف التصميم",
                                                                    tint = SolarRedError,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "الاستهلاك: ${"%.2f".format(saved.dailyKwh)} kWh/يوم • ${saved.panelCount} لوح • ${saved.batteryCount} بطارية • انفرتر ${saved.inverterWatts}W",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = SolarTextSecondary
                                                    )
                                                    if (saved.createdAt.isNotBlank()) {
                                                        Text(
                                                            text = "التاريخ: ${saved.createdAt}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = SolarTextSecondary
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                clientViewModel.openSavedDesignInCalculator(saved)
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .testTag("calc_open_design_${saved.id}")
                                                        ) {
                                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("فتح في الحاسبة")
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                clientViewModel.clearUpdateDesignState()
                                                                editingMetadataDesign = saved
                                                            },
                                                            modifier = Modifier
                                                                .weight(0.8f)
                                                                .testTag("calc_edit_design_${saved.id}")
                                                        ) {
                                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("تعديل")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedDesign?.let { design ->
        AlertDialog(
            onDismissRequest = { inspectedDesign = null },
            title = { Text(design.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalcMetricRow("إجمالي الأحمال اللحظية", "${design.totalLoadWatts.toInt()} واط")
                    CalcMetricRow("الاستهلاك اليومي", "${"%.2f".format(design.dailyKwh)} kWh")
                    CalcMetricRow("القدرة المقترحة", "${"%.2f".format(design.systemKwp)} kWp")
                    CalcMetricRow("الألواح الشمسية", "${design.panelCount} لوح (${design.panelWatts}W)")
                    CalcMetricRow("سعة البطاريات", "${"%.2f".format(design.batteryCapacityWh / 1000.0)} kWh (${design.batteryCount} بطارية)")
                    CalcMetricRow("قدرة الانفرتر", "${design.inverterWatts} واط")
                    if (design.estimatedCostYer > 0.0) {
                        CalcMetricRow("التكلفة التقديرية", com.smartsolar.app.domain.model.YemenLocaleUtils.formatYer(design.estimatedCostYer))
                    }
                    if (design.assumptionsNote.isNotBlank()) {
                        Text(
                            text = "الافتراضات: ${design.assumptionsNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarTextSecondary
                        )
                    }
                    if (design.createdAt.isNotBlank()) {
                        Text(
                            text = "تاريخ الحفظ: ${design.createdAt}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarTextSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.prepareInstallationFromSavedDesign(design)
                        inspectedDesign = null
                        onRequestInstallationWithDesign()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                ) {
                    Text("طلب تركيب بهذا التصميم")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        clientViewModel.openSavedDesignInCalculator(design)
                        inspectedDesign = null
                    }
                ) {
                    Text("فتح في الحاسبة")
                }
            }
        )
    }

    editingMetadataDesign?.let { target ->
        EditSavedSolarDesignDialog(
            design = target,
            updateState = updateDesignState,
            onSave = { newTitle, newDailyKwh, newPeakWatts ->
                clientViewModel.updateSavedSolarDesignMetadata(
                    original = target,
                    newTitle = newTitle,
                    newDailyKwhText = newDailyKwh,
                    newTotalLoadWattsText = newPeakWatts
                )
            },
            onDismiss = {
                clientViewModel.clearUpdateDesignState()
                editingMetadataDesign = null
            }
        )
    }

    pendingDeleteDesign?.let { designToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDesign = null },
            title = { Text("حذف التصميم المحفوظ") },
            text = { Text("هل أنت متأكد من رغبتك في حذف التصميم \"${designToDelete.title}\"؟") },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.deleteSavedSolarDesign(designToDelete.id)
                        pendingDeleteDesign = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDesign = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun EditSavedSolarDesignDialog(
    design: SavedSolarDesign,
    updateState: NetworkResult<SavedSolarDesign>?,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by rememberSaveable(design.id) { mutableStateOf(design.title) }
    var dailyKwhText by rememberSaveable(design.id) { mutableStateOf(design.dailyKwh.toString()) }
    var peakLoadText by rememberSaveable(design.id) {
        mutableStateOf(if (design.totalLoadWatts > 0.0) design.totalLoadWatts.toInt().toString() else "")
    }
    val isLoading = updateState is NetworkResult.Loading

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل التصميم المحفوظ") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (updateState is NetworkResult.Error) {
                    InlineResultBanner(updateState.arabicMessage, isSuccess = false)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم التصميم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_saved_design_title_input")
                )
                OutlinedTextField(
                    value = dailyKwhText,
                    onValueChange = { dailyKwhText = it },
                    label = { Text("الاستهلاك اليومي (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_saved_design_kwh_input")
                )
                OutlinedTextField(
                    value = peakLoadText,
                    onValueChange = { peakLoadText = it },
                    label = { Text("الأحمال اللحظية (واط - اختياري)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_saved_design_watts_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, dailyKwhText, peakLoadText) },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                modifier = Modifier.testTag("edit_saved_design_save_button")
            ) {
                Text(if (isLoading) "جاري الحفظ..." else "حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun CalcMetricRow(label: String, value: String) {
    Surface(
        color = SolarGreenLight.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = SolarTextPrimary)
            Text(value, style = MaterialTheme.typography.titleSmall, color = SolarGreenDark, fontWeight = FontWeight.Bold)
        }
    }
}
