package com.savemoney.app.ui.screens.funds

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.savemoney.app.R
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.ui.theme.*

@Composable
fun FundsScreen(
    onAddFund: () -> Unit,
    onEditFund: (Long) -> Unit,
    onFundDetail: (Long) -> Unit,
    onSalarySetup: () -> Unit,
    onTransfer: () -> Unit = {},
    viewModel: FundsViewModel = hiltViewModel()
) {
    val hierarchies by viewModel.hierarchies.collectAsState()
    val editedFunds by viewModel.editedFunds.collectAsState()
    val context = LocalContext.current
    var showFabMenu by remember { mutableStateOf(false) }

    // Tính toán tổng % (cho hiển thị visualizer)
    val totalRootPercent = hierarchies.sumOf {
        (editedFunds[it.parent.id] ?: it.parent.allocationPercent).toDouble()
    }.toFloat()

    val isTotalValid = kotlin.math.abs(totalRootPercent - 100f) <= 0.1f

    Scaffold(
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                // Mini action: Chuyển tiền
                androidx.compose.animation.AnimatedVisibility(
                    visible = showFabMenu,
                    enter   = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it },
                    exit    = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it }
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(8.dp), color = DarkSurfaceVariant) {
                                Text("Chuyển tiền", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.width(8.dp))
                            SmallFloatingActionButton(
                                onClick = { showFabMenu = false; onTransfer() },
                                containerColor = SecondaryAmber
                            ) { Icon(Icons.Default.SwapHoriz, null, tint = Color.White) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(8.dp), color = DarkSurfaceVariant) {
                                Text("Thêm quỹ", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(Modifier.width(8.dp))
                            SmallFloatingActionButton(
                                onClick = { showFabMenu = false; onAddFund() },
                                containerColor = PrimaryTeal
                            ) { Icon(Icons.Default.Add, null, tint = Color.White) }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                FloatingActionButton(
                    onClick         = { showFabMenu = !showFabMenu },
                    containerColor  = PrimaryTeal,
                    contentColor    = Color.White,
                    shape           = CircleShape
                ) {
                    Icon(
                        if (showFabMenu) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = if (showFabMenu) "Đóng" else "Thêm Quỹ"
                    )
                }
            }
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(24.dp))
                
                // Header
                Text(
                    text = "Quản lý Quỹ", 
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Phân bổ thu nhập của bạn vào các quỹ.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
                
                Spacer(Modifier.height(24.dp))

                // Progress Visualizer
                AllocationVisualizer(totalRootPercent, isTotalValid)

                Spacer(Modifier.height(24.dp))

                // Danh sách Quỹ
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(hierarchies) { item ->
                        val currentParentPercent = editedFunds[item.parent.id] ?: item.parent.allocationPercent
                        
                        FundRow(
                            fund = item.parent,
                            editedPercent = currentParentPercent,
                            onPercentChange = { viewModel.updateAllocation(item.parent.id, it) },
                            onEdit = { onEditFund(item.parent.id) },
                            isSubFund = false,
                            isValid = true // Root validates against total, shown globally
                        )
                        
                        // Sub Funds
                        if (item.children.isNotEmpty()) {
                            val totalChildren = item.children.sumOf { 
                                (editedFunds[it.id] ?: it.allocationPercent).toDouble() 
                            }.toFloat()
                            val isChildrenValid = kotlin.math.abs(totalChildren - currentParentPercent) <= 0.1f

                            Column(modifier = Modifier.padding(start = 24.dp, top = 4.dp, bottom = 12.dp)) {
                                item.children.forEach { child ->
                                    FundRow(
                                        fund = child,
                                        editedPercent = editedFunds[child.id] ?: child.allocationPercent,
                                        onPercentChange = { viewModel.updateAllocation(child.id, it) },
                                        onEdit = { onEditFund(child.id) },
                                        isSubFund = true,
                                        isValid = isChildrenValid
                                    )
                                }
                                if (!isChildrenValid) {
                                    Text(
                                        text = "⚠ Tổng quỹ con (${String.format("%.1f", totalChildren)}%) chưa khớp quỹ cha (${String.format("%.1f", currentParentPercent)}%)",
                                        color = AccentRed,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }

            // Nút Lưu thay đổi (Save)
            AnimatedVisibility(
                visible = editedFunds.isNotEmpty(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.saveChanges(
                            onSuccess = { Toast.makeText(context, "Đã lưu thay đổi", Toast.LENGTH_SHORT).show() },
                            onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTotalValid) PrimaryTeal else Color.Gray
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Text(
                        text = "Lưu Phân Bổ", 
                        fontSize = 16.sp, 
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun AllocationVisualizer(totalPercent: Float, isValid: Boolean) {
    val animatedProgress by animateFloatAsState(
        targetValue = totalPercent / 100f,
        animationSpec = tween(500),
        label = "progress"
    )
    
    val progressColor = when {
        totalPercent > 100f -> AccentRed
        totalPercent == 100f -> PrimaryTeal
        else -> SecondaryAmber
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = DarkSurfaceVariant
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tổng phân bổ", 
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "${String.format("%.1f", totalPercent)}%", 
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = progressColor
                )
            }
            Spacer(Modifier.height(12.dp))
            
            // Thanh Progress
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = animatedProgress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(progressColor)
                )
            }
            
            if (!isValid) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AccentRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (totalPercent > 100f) "Vượt quá 100%! Vui lòng giảm bớt." else "Chưa đạt 100%. Hãy phân bổ thêm.",
                        color = AccentRed,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FundRow(
    fund: FundEntity,
    editedPercent: Float,
    onPercentChange: (Float) -> Unit,
    onEdit: () -> Unit,
    isSubFund: Boolean,
    isValid: Boolean
) {
    val bgColor = if (isSubFund) Color.Transparent else DarkSurfaceVariant
    val borderColor = if (!isValid && isSubFund) AccentRed.copy(alpha = 0.5f) else Color.Transparent
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onEdit)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = fund.icon, fontSize = 20.sp)
            }
            
            Spacer(Modifier.width(16.dp))
            
            // Tên Quỹ
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fund.name, 
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSubFund) FontWeight.Medium else FontWeight.Bold,
                    color = Color.White
                )
            }
            
            // Phần trăm Input Area
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = if (editedPercent == 0f) "0" else editedPercent.toString().removeSuffix(".0"),
                        onValueChange = { 
                            if (it.isEmpty()) onPercentChange(0f)
                            else it.toFloatOrNull()?.let { v -> onPercentChange(v) }
                        },
                        textStyle = TextStyle(
                            color = PrimaryTeal,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        cursorBrush = SolidColor(PrimaryTeal),
                        modifier = Modifier.weight(1f)
                    )
                    Text(text = "%", color = PrimaryTeal, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 2.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundWizardScreen(
    fundIdToEdit: Long? = null,
    onDone: () -> Unit,
    viewModel: FundsViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("🎯") }
    var percent by remember { mutableStateOf("10") }
    
    var isSubFund by remember { mutableStateOf(false) }
    var selectedParentId by remember { mutableStateOf<Long?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    val hierarchies by viewModel.hierarchies.collectAsState()
    val context = LocalContext.current
    val selectedFund by viewModel.selectedFund.collectAsState()

    LaunchedEffect(fundIdToEdit) {
        viewModel.loadFundToEdit(fundIdToEdit)
    }

    LaunchedEffect(selectedFund) {
        selectedFund?.let { fund ->
            name = fund.name
            icon = fund.icon
            percent = if (fund.allocationPercent == 0f) "0" else fund.allocationPercent.toString().removeSuffix(".0")
            isSubFund = fund.parentId != null
            selectedParentId = fund.parentId
        }
    }
    
    val isEditMode = fundIdToEdit != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkBackground, DarkSurface)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (isEditMode) "Chỉnh Sửa Quỹ" else "Tạo Quỹ Mới", 
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(24.dp))

            // Loại quỹ (Segmented Control giả lập)
            if (!isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (!isSubFund) PrimaryTeal else Color.Transparent)
                            .clickable { isSubFund = false; selectedParentId = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Quỹ Gốc", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isSubFund) PrimaryTeal else Color.Transparent)
                            .clickable { isSubFund = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Quỹ Con", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
    
                Spacer(Modifier.height(32.dp))
            }

            // Input Fields
            OutlinedTextField(
                value = name, 
                onValueChange = { name = it }, 
                label = { Text("Tên quỹ mới") }, 
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryTeal,
                    focusedLabelColor = PrimaryTeal,
                    unfocusedBorderColor = Color.White.copy(0.3f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = icon, 
                    onValueChange = { icon = it }, 
                    label = { Text("Icon") }, 
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTeal,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = percent, 
                    onValueChange = { percent = it }, 
                    label = { Text("Mức phân bổ (%)") }, 
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(2f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryTeal,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            // Lựa chọn Quỹ Cha
            AnimatedVisibility(visible = isSubFund) {
                Column {
                    Text("Chọn quản lý dưới quỹ:", color = Color.White.copy(0.7f), fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DarkSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            hierarchies.forEach { h ->
                                val isSelected = selectedParentId == h.parent.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) PrimaryTeal.copy(0.15f) else Color.Transparent)
                                        .clickable { selectedParentId = h.parent.id }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = h.parent.icon, fontSize = 20.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(text = h.parent.name, color = Color.White, modifier = Modifier.weight(1f))
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = PrimaryTeal)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !isSubFund) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimaryTeal.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = PrimaryTeal)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Quỹ gốc mới sẽ được trích trực tiếp % từ quỹ Nhu cầu thiết yếu.",
                            color = PrimaryTeal,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            
            if (isEditMode) {
                Button(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed.copy(alpha = 0.2f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentRed)
                ) {
                    Text("Xóa Quỹ", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AccentRed)
                }
            }

            Button(
                onClick = {
                    val p = percent.toFloatOrNull() ?: 0f
                    if (isSubFund && selectedParentId == null) {
                        Toast.makeText(context, "Vui lòng chọn quỹ cha", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val finalParentId = if (isSubFund) selectedParentId else null
                    viewModel.saveFund(
                        fundId = fundIdToEdit,
                        name = name, icon = icon, color = "#2196F3", percent = p, parentId = finalParentId,
                        onSuccess = onDone,
                        onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal)
            ) {
                Text(if (isEditMode) "Lưu Thay Đổi" else "Hoàn Tất Thêm Quỹ", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.height(24.dp))
            
            if (showDeleteDialog && fundIdToEdit != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Xác nhận xóa quỹ") },
                    text = { Text("Bạn có chắc chắn muốn xóa quỹ '$name' không? Hành động này không thể hoàn tác.") },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.deleteFund(
                                fundId = fundIdToEdit,
                                onSuccess = {
                                    showDeleteDialog = false
                                    Toast.makeText(context, "Đã xóa quỹ", Toast.LENGTH_SHORT).show()
                                    onDone()
                                },
                                onError = { errorMsg ->
                                    showDeleteDialog = false
                                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                }
                            )
                        }) {
                            Text("Xóa", color = AccentRed)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Hủy", color = Color.White)
                        }
                    },
                    containerColor = DarkSurfaceVariant,
                    titleContentColor = Color.White,
                    textContentColor = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

