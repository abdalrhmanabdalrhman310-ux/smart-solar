package com.smartsolar.app.ui.screens.auth

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.ServerConfig
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.MultiAttachmentPickerField
import com.smartsolar.app.ui.components.MultiImagePickerField
import com.smartsolar.app.ui.components.SingleImagePickerField
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.YemeniCitySelectorField
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarAmberSoft
import com.smartsolar.app.ui.theme.SolarBackground
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarTextPrimary
import com.smartsolar.app.ui.theme.SolarTextSecondary
import com.smartsolar.app.ui.theme.SolarWhite
import com.smartsolar.app.ui.components.SolarButtonShape
import com.smartsolar.app.ui.components.SolarInputFieldShape
import com.smartsolar.app.ui.components.solarOutlinedTextFieldColors
import com.smartsolar.app.ui.viewmodel.AuthModeTab
import com.smartsolar.app.ui.viewmodel.AuthViewModel

@Composable
fun AuthScreen(
    authViewModel: AuthViewModel,
    serverConfig: ServerConfig,
    sessionExpiredBanner: String?,
    onDismissSessionExpiredBanner: () -> Unit,
    onAuthSuccess: (UserSession) -> Unit,
    onOpenServerSettings: () -> Unit,
    onContinueAsGuest: (() -> Unit)? = null
) {
    var activeTab by rememberSaveable { mutableStateOf(AuthModeTab.LOGIN) }
    val authResult by authViewModel.authResult.collectAsState()

    LaunchedEffect(authResult) {
        val success = authResult as? NetworkResult.Success
        if (success != null) {
            authViewModel.clearState()
            onAuthSuccess(success.data)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SolarWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            // Top Utility Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onContinueAsGuest != null) {
                    TextButton(
                        onClick = onContinueAsGuest,
                        modifier = Modifier.testTag("auth_browse_guest_button")
                    ) {
                        Text("تصفح كزائر", color = SolarGreenDark)
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                IconButton(
                    onClick = onOpenServerSettings,
                    modifier = Modifier.testTag("auth_server_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "إعدادات خادم PHP",
                        tint = SolarGreenDark
                    )
                }
            }

            // Centered Smart Solar Brand Mark
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SolarGreenLight.copy(alpha = 0.6f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SolarBorderLight),
                    modifier = Modifier.size(76.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_smart_solar_mark),
                        contentDescription = "شعار Smart Solar",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Smart Solar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SolarGreenDark
                )
                Text(
                    text = "مرحباً بك في بوابة الطاقة الشمسية الذكية",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Server connection indicator
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenServerSettings)
                    .testTag("auth_server_status_banner"),
                shape = RoundedCornerShape(12.dp),
                color = if (serverConfig.isConfigured) SolarGreenLight else SolarAmberSoft
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (serverConfig.isConfigured) Icons.Default.Settings else Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (serverConfig.isConfigured) SolarGreenDark else SolarAmberAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (serverConfig.isConfigured) {
                                "متصل بالخادم: ${serverConfig.baseUrl}"
                            } else {
                                "لم يتم تحديد عنوان خادم PHP بعد — اضغط هنا لضبطه"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarTextPrimary
                        )
                    }
                }
            }

            if (sessionExpiredBanner != null) {
                Spacer(modifier = Modifier.height(10.dp))
                InlineResultBanner(message = sessionExpiredBanner, isSuccess = false)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(AuthModeTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = {
                            activeTab = tab
                            authViewModel.clearState()
                            onDismissSessionExpiredBanner()
                        },
                        label = { Text(tab.arabicTitle) },
                        modifier = Modifier.testTag("auth_tab_${tab.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val isLoading = authResult is NetworkResult.Loading
            val errorMsg = (authResult as? NetworkResult.Error)?.arabicMessage

            SolarCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (errorMsg != null) {
                        InlineResultBanner(message = errorMsg, isSuccess = false)
                    }

                    when (activeTab) {
                        AuthModeTab.LOGIN -> LoginForm(
                            isLoading = isLoading,
                            onSubmit = { email, password, remember ->
                                authViewModel.login(email, password, remember)
                            }
                        )
                        AuthModeTab.CLIENT_REGISTER -> ClientRegisterForm(
                            isLoading = isLoading,
                            onSubmit = { name, email, phone, city, pass, confirmPass, address, avatarUri ->
                                authViewModel.registerClient(
                                    fullName = name,
                                    email = email,
                                    phone = phone,
                                    city = city,
                                    password = pass,
                                    confirmPassword = confirmPass,
                                    address = address,
                                    avatarUri = avatarUri
                                )
                            }
                        )
                        AuthModeTab.ENGINEER_REGISTER -> EngineerRegisterForm(
                            isLoading = isLoading,
                            onSubmit = { name, age, email, phone, city, pass, confirmPass, spec, qual, years, avail, bio, projects, avatar, portfolio, certs ->
                                authViewModel.registerEngineer(
                                    fullName = name,
                                    ageText = age,
                                    email = email,
                                    phone = phone,
                                    city = city,
                                    password = pass,
                                    confirmPassword = confirmPass,
                                    specialization = spec,
                                    qualification = qual,
                                    yearsExperienceText = years,
                                    availability = avail,
                                    bio = bio,
                                    previousProjects = projects,
                                    avatarUri = avatar,
                                    portfolioUris = portfolio,
                                    certificateUris = certs
                                )
                            }
                        )
                        AuthModeTab.VENDOR_REGISTER -> VendorRegisterForm(
                            isLoading = isLoading,
                            onSubmit = { vendorName, email, phone, city, storeAddress, pass, confirmPass, storeName, businessType, storeDesc, commReg, avatar, storeImg ->
                                authViewModel.registerVendor(
                                    vendorName = vendorName,
                                    email = email,
                                    phone = phone,
                                    city = city,
                                    storeAddress = storeAddress,
                                    password = pass,
                                    confirmPassword = confirmPass,
                                    storeName = storeName,
                                    businessType = businessType,
                                    storeDescription = storeDesc,
                                    commercialRegister = commReg,
                                    storeAvatarUri = avatar,
                                    storeImageUri = storeImg
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginForm(
    isLoading: Boolean,
    onSubmit: (String, String, Boolean) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var rememberSession by rememberSaveable { mutableStateOf(true) }

    Text(
        text = "تسجيل الدخول",
        style = MaterialTheme.typography.headlineSmall,
        color = SolarTextPrimary
    )
    Text(
        text = "أدخل بيانات حسابك للمتابعة إلى خدمات المنصة.",
        style = MaterialTheme.typography.bodySmall,
        color = SolarTextSecondary
    )
    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("البريد الإلكتروني") },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = SolarGreenPrimary) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        shape = SolarInputFieldShape,
        colors = solarOutlinedTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("login_email_input")
    )
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("كلمة المرور") },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = SolarGreenPrimary) },
        trailingIcon = {
            IconButton(
                onClick = { showPassword = !showPassword },
                modifier = Modifier.testTag("login_toggle_password_button")
            ) {
                Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                    tint = SolarTextSecondary
                )
            }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        shape = SolarInputFieldShape,
        colors = solarOutlinedTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("login_password_input")
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { rememberSession = !rememberSession }
    ) {
        Checkbox(
            checked = rememberSession,
            onCheckedChange = { rememberSession = it },
            modifier = Modifier.testTag("login_remember_checkbox")
        )
        Text(
            text = "تذكر الجلسة على هذا الجهاز",
            style = MaterialTheme.typography.bodyMedium,
            color = SolarTextPrimary
        )
    }
    Button(
        onClick = { onSubmit(email, password, rememberSession) },
        enabled = !isLoading,
        shape = SolarButtonShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("login_submit_button"),
        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(22.dp))
        } else {
            Text("تسجيل الدخول", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ClientRegisterForm(
    isLoading: Boolean,
    onSubmit: (String, String, String, String, String, String, String, Uri?) -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }

    Text(
        text = "إنشاء حساب عميل جديد",
        style = MaterialTheme.typography.headlineSmall,
        color = SolarTextPrimary
    )
    SingleImagePickerField(
        label = "الصورة الشخصية (اختياري)",
        selectedUri = avatarUri,
        onImageSelected = { avatarUri = it },
        testTag = "client_reg_avatar_picker"
    )
    OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = { Text("الاسم الكامل") },
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("client_reg_name_input")
    )
    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("البريد الإلكتروني") },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("client_reg_email_input")
    )
    OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("رقم الهاتف اليمني (مثال: 777123456)") },
        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("client_reg_phone_input")
    )
    YemeniCitySelectorField(
        city = city,
        onCityChanged = { city = it },
        label = "المدينة / المحافظة",
        inputTestTag = "client_reg_city_input"
    )
    OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        label = { Text("العنوان") },
        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("client_reg_address_input")
    )
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("كلمة المرور") },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                )
            }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("client_reg_password_input")
    )
    OutlinedTextField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it },
        label = { Text("تأكيد كلمة المرور") },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("client_reg_confirm_password_input")
    )
    Button(
        onClick = { onSubmit(fullName, email, phone, city, password, confirmPassword, address, avatarUri) },
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("client_reg_submit_button"),
        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(22.dp))
        } else {
            Text("إنشاء حساب العميل", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EngineerRegisterForm(
    isLoading: Boolean,
    onSubmit: (
        String, String, String, String, String, String, String,
        String, String, String, EngineerAvailability, String, String,
        Uri?, List<Uri>, List<Uri>
    ) -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var specialization by rememberSaveable { mutableStateOf("") }
    var qualification by rememberSaveable { mutableStateOf("") }
    var yearsExperience by rememberSaveable { mutableStateOf("") }
    var selectedAvailability by rememberSaveable { mutableStateOf(EngineerAvailability.AVAILABLE) }
    var bio by rememberSaveable { mutableStateOf("") }
    var previousProjects by rememberSaveable { mutableStateOf("") }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var portfolioUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var certificateUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    Text(
        text = "الانضمام كمهندس طاقة شمسية",
        style = MaterialTheme.typography.headlineSmall,
        color = SolarTextPrimary
    )
    Text(
        text = "ملاحظة: يخضع حساب المهندس لمراجعة وموافقة الإدارة قبل تفعيل لوحة المهام.",
        style = MaterialTheme.typography.bodySmall,
        color = SolarTextSecondary
    )
    OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = { Text("الاسم الكامل") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_name_input")
    )
    OutlinedTextField(
        value = age,
        onValueChange = { age = it },
        label = { Text("العمر") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_age_input")
    )
    OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("رقم الهاتف اليمني (مثال: 777123456)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_phone_input")
    )
    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("البريد الإلكتروني") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_email_input")
    )
    YemeniCitySelectorField(
        city = city,
        onCityChanged = { city = it },
        label = "المدينة / المحافظة",
        inputTestTag = "eng_reg_city_input"
    )
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("كلمة المرور") },
        trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                )
            }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_password_input")
    )
    OutlinedTextField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it },
        label = { Text("تأكيد كلمة المرور") },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_confirm_password_input")
    )
    OutlinedTextField(
        value = qualification,
        onValueChange = { qualification = it },
        label = { Text("المؤهل العلمي") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_qual_input")
    )
    OutlinedTextField(
        value = specialization,
        onValueChange = { specialization = it },
        label = { Text("التخصص (مثلاً: تصميم وتركيب الأنظمة الهجينة)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_spec_input")
    )
    OutlinedTextField(
        value = yearsExperience,
        onValueChange = { yearsExperience = it },
        label = { Text("سنوات الخبرة") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_years_input")
    )

    Text("حالة التوفر المبدئية", style = MaterialTheme.typography.titleSmall)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(EngineerAvailability.AVAILABLE, EngineerAvailability.UNAVAILABLE).forEach { avail ->
            FilterChip(
                selected = selectedAvailability == avail,
                onClick = { selectedAvailability = avail },
                label = { Text(avail.arabicLabel) },
                modifier = Modifier.testTag("eng_reg_status_${avail.apiValue}"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SolarGreenPrimary,
                    selectedLabelColor = SolarWhite
                )
            )
        }
    }

    OutlinedTextField(
        value = bio,
        onValueChange = { bio = it },
        label = { Text("نبذة عن الخبرات") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_bio_input")
    )
    OutlinedTextField(
        value = previousProjects,
        onValueChange = { previousProjects = it },
        label = { Text("الأعمال والمشاريع السابقة") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("eng_reg_projects_input")
    )

    SingleImagePickerField(
        label = "الصورة الشخصية",
        selectedUri = avatarUri,
        onImageSelected = { avatarUri = it },
        testTag = "eng_reg_avatar_picker"
    )
    MultiImagePickerField(
        label = "صور الأعمال السابقة",
        selectedUris = portfolioUris,
        onImagesChanged = { portfolioUris = it },
        testTag = "eng_reg_portfolio_picker"
    )
    MultiAttachmentPickerField(
        label = "الشهادات والمرفقات (إن وجدت)",
        selectedUris = certificateUris,
        onAttachmentsChanged = { certificateUris = it },
        testTag = "eng_reg_certificates_picker"
    )

    Button(
        onClick = {
            onSubmit(
                fullName, age, email, phone, city, password, confirmPassword, specialization,
                qualification, yearsExperience, selectedAvailability, bio, previousProjects,
                avatarUri, portfolioUris, certificateUris
            )
        },
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("eng_reg_submit_button"),
        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(22.dp))
        } else {
            Text("إرسال طلب الانضمام كمهندس", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun VendorRegisterForm(
    isLoading: Boolean,
    onSubmit: (
        String, String, String, String, String, String, String,
        String, String, String, String, Uri?, Uri?
    ) -> Unit
) {
    var vendorName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var storeAddress by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var storeName by rememberSaveable { mutableStateOf("") }
    var businessType by rememberSaveable { mutableStateOf("") }
    var storeDescription by rememberSaveable { mutableStateOf("") }
    var commercialRegister by rememberSaveable { mutableStateOf("") }
    var storeAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var storeImageUri by remember { mutableStateOf<Uri?>(null) }

    Text(
        text = "الانضمام كبائع منتجات طاقة شمسية",
        style = MaterialTheme.typography.headlineSmall,
        color = SolarTextPrimary
    )
    Text(
        text = "ملاحظة: يخضع حساب المتجر لمراجعة وموافقة الإدارة قبل إدارة المنتجات والطلبات.",
        style = MaterialTheme.typography.bodySmall,
        color = SolarTextSecondary
    )
    OutlinedTextField(
        value = vendorName,
        onValueChange = { vendorName = it },
        label = { Text("اسم البائع") },
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_name_input")
    )
    OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("رقم الهاتف اليمني (مثال: 777123456)") },
        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_phone_input")
    )
    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text("البريد الإلكتروني") },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_email_input")
    )
    OutlinedTextField(
        value = storeName,
        onValueChange = { storeName = it },
        label = { Text("اسم المحل أو المؤسسة") },
        leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_store_input")
    )
    OutlinedTextField(
        value = businessType,
        onValueChange = { businessType = it },
        label = { Text("نوع النشاط التجاري (مثلاً: ألواح وبطاريات / مستلزمات شمسية)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_business_type_input")
    )
    YemeniCitySelectorField(
        city = city,
        onCityChanged = { city = it },
        label = "المدينة / المحافظة",
        inputTestTag = "vendor_reg_city_input"
    )
    OutlinedTextField(
        value = storeAddress,
        onValueChange = { storeAddress = it },
        label = { Text("عنوان المحل") },
        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_address_input")
    )
    OutlinedTextField(
        value = commercialRegister,
        onValueChange = { commercialRegister = it },
        label = { Text("رقم السجل التجاري (إن وجد)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_cr_input")
    )
    OutlinedTextField(
        value = storeDescription,
        onValueChange = { storeDescription = it },
        label = { Text("وصف المحل") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_description_input")
    )
    OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text("كلمة المرور") },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                )
            }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_password_input")
    )
    OutlinedTextField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it },
        label = { Text("تأكيد كلمة المرور") },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("vendor_reg_confirm_password_input")
    )

    SingleImagePickerField(
        label = "صورة المحل",
        selectedUri = storeImageUri,
        onImageSelected = { storeImageUri = it },
        testTag = "vendor_reg_image_picker"
    )
    SingleImagePickerField(
        label = "شعار المحل / الصورة الشخصية (إن وجد)",
        selectedUri = storeAvatarUri,
        onImageSelected = { storeAvatarUri = it },
        testTag = "vendor_reg_logo_picker"
    )

    Button(
        onClick = {
            onSubmit(
                vendorName, email, phone, city, storeAddress, password, confirmPassword,
                storeName, businessType, storeDescription, commercialRegister, storeAvatarUri, storeImageUri
            )
        },
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("vendor_reg_submit_button"),
        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(22.dp))
        } else {
            Text("إرسال طلب الانضمام كبائع", style = MaterialTheme.typography.labelLarge)
        }
    }
}
