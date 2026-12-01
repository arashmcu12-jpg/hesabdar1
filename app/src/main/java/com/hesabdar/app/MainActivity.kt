package com.hesabdar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Entry(val id: Long, val name: String, val date: String, val amount: String,
                 val note: String, val kind: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("hesabdar", MODE_PRIVATE)
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
            var english by remember { mutableStateOf(prefs.getBoolean("english", false)) }
            var pin by remember { mutableStateOf(prefs.getString("pin", "") ?: "") }
            var entries by remember {
                mutableStateOf(runCatching {
                    val raw = prefs.getString("entries", "[]") ?: "[]"
                    Gson().fromJson<List<Entry>>(raw, object : TypeToken<List<Entry>>() {}.type) ?: emptyList()
                }.getOrDefault(emptyList()))
            }
            fun persist(list: List<Entry>) {
                entries = list
                prefs.edit().putString("entries", Gson().toJson(list)).apply()
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme(
                primary = Color(0xFF63D6B5), background = Color(0xFF101A20),
                surface = Color(0xFF19262D), onSurface = Color(0xFFEAF2F3)
            ) else lightColorScheme(
                primary = Color(0xFF087F68), background = Color(0xFFF5F8F7),
                surface = Color.White, onSurface = Color(0xFF172A27)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HesabdarApp(entries, ::persist, dark, english, pin,
                        onDark = { dark = it; prefs.edit().putBoolean("dark", it).apply() },
                        onEnglish = { english = it; prefs.edit().putBoolean("english", it).apply() },
                        onPin = { pin = it; prefs.edit().putString("pin", it).apply() })
                }
            }
        }
    }
}

@Composable
fun HesabdarApp(entries: List<Entry>, save: (List<Entry>) -> Unit, dark: Boolean, english: Boolean,
                pin: String, onDark: (Boolean) -> Unit, onEnglish: (Boolean) -> Unit, onPin: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var editor by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Entry?>(null) }
    var showSettingsPin by remember { mutableStateOf(false) }
    val fa = !english
    fun t(f: String, e: String) = if (fa) f else e
    val visible = entries.filter {
        (filter == "all" || it.kind == filter) &&
        (query.isBlank() || it.name.contains(query, true) || it.date.contains(query) || it.note.contains(query, true))
    }.sortedByDescending { it.id }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(t("حساب‌دار", "Hesabdar"), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(t("مدیریت ساده حساب‌های خیاطی", "Simple tailoring accounts"), color = MaterialTheme.colorScheme.onSurface.copy(.6f), fontSize = 12.sp)
            }
            IconButton(onClick = { editor = true; selected = null }) {
                Icon(Icons.Default.AddCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            }
        }
        when (tab) {
            0 -> {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                        placeholder = { Text(t("جست‌وجوی نام یا تاریخ...", "Search name or date...")) },
                        leadingIcon = { Icon(Icons.Default.Search, null) })
                    Spacer(Modifier.width(8.dp))
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }) { Icon(Icons.Default.FilterList, null); Text(t("فیلتر", "Filter")) }
                        DropdownMenu(expanded, { expanded = false }) {
                            listOf("all" to t("همه", "All"), "واریزی" to t("واریزی", "Income"), "انتقالی" to t("انتقالی", "Transfer")).forEach { (v, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { filter = v; expanded = false })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (entries.isEmpty()) Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text(t("هیچ حسابی ساخته نشده است", "No accounts have been created"))
                } else if (visible.isEmpty()) Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text(t("اطلاعات واردشده معتبر نیست", "No matching information found"))
                } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visible, key = { it.id }) { item ->
                        Card(Modifier.fillMaxWidth().clickable { selected = item }, shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primary.copy(.12f), CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(if (item.kind == "واریزی") Icons.Default.CallReceived else Icons.Default.SwapHoriz, null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.Bold)
                                    Text(item.date + "  •  " + item.kind, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(.6f))
                                }
                                Text(item.amount + " تومان", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            1 -> Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(t("تنظیمات", "Settings"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(t("حالت تاریک", "Dark mode")); Switch(dark, onDark)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(t("زبان انگلیسی", "English language")); Switch(english, onEnglish)
                }
                Button(onClick = { showSettingsPin = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, null); Spacer(Modifier.width(8.dp)); Text(t("تنظیم رمز برنامه", "Set app PIN"))
                }
                Text(t("اطلاعات این نسخه فقط روی همین گوشی ذخیره می‌شود.", "This version stores data on this device only."), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(.6f))
            }
            else -> Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(t("حساب من", "My account"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(t("همگام‌سازی ابری و ورود با ایمیل در مرحله بعدی اضافه می‌شود.", "Email sign-in and cloud sync will be added in a later version."))
                Text(t("در نسخه فعلی، حساب‌ها به‌صورت آفلاین روی گوشی نگهداری می‌شوند.", "Your records are stored offline on this phone in this version."))
            }
        }
        NavigationBar {
            NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text(t("تنظیمات", "Settings")) })
            NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text(t("خانه", "Home")) })
            NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.Person, null) }, label = { Text(t("حساب من", "My account")) })
        }
    }
    if (editor) EntryDialog(selected, onDismiss = { editor = false }, onSave = { item ->
        save(if (selected == null) entries + item else entries.map { if (it.id == item.id) item else it })
        editor = false
    })
    selected?.let { item ->
        AlertDialog(onDismissRequest = { selected = null }, title = { Text(item.name) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t("تاریخ: ", "Date: ") + item.date)
                Text(t("مبلغ: ", "Amount: ") + item.amount + " تومان")
                Text(t("نوع: ", "Type: ") + item.kind)
                if (item.note.isNotBlank()) Text(t("توضیحات: ", "Notes: ") + item.note)
            } },
            confirmButton = { TextButton(onClick = { selected = null; editor = true }) { Text(t("ویرایش", "Edit")) } },
            dismissButton = { TextButton(onClick = { save(entries.filterNot { it.id == item.id }); selected = null }) { Text(t("حذف", "Delete")) } })
    }
    if (showSettingsPin) PinDialog(pin, { showSettingsPin = false }, onPin)
}

@Composable
fun EntryDialog(old: Entry?, onDismiss: () -> Unit, onSave: (Entry) -> Unit) {
    var name by remember { mutableStateOf(old?.name ?: "") }
    var date by remember { mutableStateOf(old?.date ?: "") }
    var amount by remember { mutableStateOf(old?.amount ?: "") }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var kind by remember { mutableStateOf(old?.kind ?: "واریزی") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (old == null) "ایجاد حساب" else "ویرایش حساب") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("نام حساب") }, singleLine = true)
            OutlinedTextField(date, { date = it.filter { c -> c.isDigit() || c == '/' }.take(10) }, label = { Text("تاریخ شمسی (مثلاً ۱۴۰۵/۰۹/۰۱)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == ',' } }, label = { Text("مبلغ (تومان)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(note, { note = it }, label = { Text("توضیحات (اختیاری)") }, minLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = kind == "واریزی", onClick = { kind = "واریزی" }, label = { Text("واریزی") })
                Spacer(Modifier.width(8.dp))
                FilterChip(selected = kind == "انتقالی", onClick = { kind = "انتقالی" }, label = { Text("انتقالی") })
            }
            if (error) Text("نام، تاریخ و مبلغ را کامل وارد کنید.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = {
            if (name.isBlank() || date.isBlank() || amount.isBlank()) error = true
            else onSave(Entry(old?.id ?: System.currentTimeMillis(), name.trim(), date, amount, note.trim(), kind))
        }) { Text("ایجاد حساب") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}

@Composable
fun PinDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("رمز برنامه") },
        text = { Column {
            Text(if (current.isBlank()) "برای تعیین رمز جدید، یک رمز وارد کنید." else "برای تغییر یا برداشتن رمز، رمز جدید را وارد کنید؛ خالی گذاشتن رمز را برمی‌دارد.")
            OutlinedTextField(value, { value = it.filter(Char::isDigit).take(8) }, label = { Text("رمز") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        } },
        confirmButton = { TextButton(onClick = { onSave(value); onDismiss() }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } })
}
