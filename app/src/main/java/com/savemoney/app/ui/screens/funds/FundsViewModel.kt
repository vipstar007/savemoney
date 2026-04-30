package com.savemoney.app.ui.screens.funds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.local.entity.FundEntity
import com.savemoney.app.data.repository.FundRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FundHierarchy(
    val parent: FundEntity,
    val children: List<FundEntity>
)

@HiltViewModel
class FundsViewModel @Inject constructor(
    private val fundRepository: FundRepository
) : ViewModel() {

    val hierarchies: StateFlow<List<FundHierarchy>> = fundRepository.getAllFunds()
        .map { allFunds ->
            val parents = allFunds.filter { it.parentId == null }
            val childrenMap = allFunds.filter { it.parentId != null }.groupBy { it.parentId }
            
            parents.map { parent ->
                FundHierarchy(
                    parent = parent,
                    children = childrenMap[parent.id] ?: emptyList()
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _editedFunds = MutableStateFlow<Map<Long, Float>>(emptyMap())
    val editedFunds: StateFlow<Map<Long, Float>> = _editedFunds

    private val _selectedFund = MutableStateFlow<FundEntity?>(null)
    val selectedFund: StateFlow<FundEntity?> = _selectedFund

    fun loadFundToEdit(fundId: Long?) {
        viewModelScope.launch {
            if (fundId == null) {
                _selectedFund.value = null
            } else {
                _selectedFund.value = fundRepository.getFundById(fundId)
            }
        }
    }

    fun deleteFund(fundId: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val fundToDelete = fundRepository.getFundById(fundId)
            if (fundToDelete == null) {
                onError("Không tìm thấy quỹ để xóa.")
                return@launch
            }
            if (fundToDelete.isSystemFund) {
                onError("Không thể xóa quỹ mặc định của hệ thống.")
                return@launch
            }
            if (fundToDelete.currentAmount > 0) {
                onError("Không thể xóa quỹ đang có số dư. Vui lòng chuyển tiền sang quỹ khác trước.")
                return@launch
            }

            val allFunds = fundRepository.getAllFunds().first()
            val children = allFunds.filter { it.parentId == fundId }
            if (children.isNotEmpty()) {
                onError("Không thể xóa quỹ gốc đang chứa quỹ con.")
                return@launch
            }

            fundRepository.deleteFund(fundToDelete)
            onSuccess()
        }
    }

    fun updateAllocation(fundId: Long, newPercent: Float) {
        _editedFunds.update { current ->
            current.toMutableMap().apply { put(fundId, newPercent) }
        }
    }

    fun saveChanges(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val allFunds = fundRepository.getAllFunds().first()
            val edits = _editedFunds.value

            // Apply edits to memory
            val updatedFunds = allFunds.map { fund ->
                val newPercent = edits[fund.id]
                if (newPercent != null) fund.copy(allocationPercent = newPercent) else fund
            }

            // Validate Root sums
            val parents = updatedFunds.filter { it.parentId == null }
            val childrenMap = updatedFunds.filter { it.parentId != null }.groupBy { it.parentId }

            val totalRoot = parents.sumOf { it.allocationPercent.toDouble() }.toFloat()
            if (kotlin.math.abs(totalRoot - 100f) > 0.1f) {
                onError("Tổng % các quỹ gốc phải bằng 100%. Hiện tại: ${String.format("%.1f", totalRoot)}%")
                return@launch
            }

            // Validate Children sums
            for (parent in parents) {
                val children = childrenMap[parent.id] ?: emptyList()
                if (children.isNotEmpty()) {
                    val totalChildren = children.sumOf { it.allocationPercent.toDouble() }.toFloat()
                    if (kotlin.math.abs(totalChildren - parent.allocationPercent) > 0.1f) {
                        onError("Hạn mức của quỹ con trong '${parent.name}' phải bằng ${parent.allocationPercent}%. Hiện tại: ${String.format("%.1f", totalChildren)}%")
                        return@launch
                    }
                }
            }

            // Save to DB
            updatedFunds.forEach {
                if (edits.containsKey(it.id)) {
                    fundRepository.updateFund(it)
                }
            }
            _editedFunds.value = emptyMap()
            onSuccess()
        }
    }

    fun saveFund(
        fundId: Long?, name: String, icon: String, color: String,
        percent: Float, parentId: Long?,
        onSuccess: () -> Unit, onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) {
                onError("Tên quỹ không được để trống.")
                return@launch
            }
            if (percent <= 0f || percent > 100f) {
                onError("Mức phân bổ phải nằm trong khoảng 0–100%.")
                return@launch
            }

            val allFunds = fundRepository.getAllFunds().first()

            if (fundId != null) {
                // ── Update existing fund ─────────────────────────────────────
                val existingFund = fundRepository.getFundById(fundId)
                if (existingFund != null) {
                    fundRepository.updateFund(
                        existingFund.copy(name = trimmedName, icon = icon, color = color, allocationPercent = percent)
                    )
                    onSuccess()
                } else {
                    onError("Không tìm thấy quỹ để cập nhật.")
                }
                return@launch
            }

            // ── Insert new fund ─────────────────────────────────────────────
            if (parentId == null) {
                // Thêm quỹ gốc mới: trích % từ quỹ có fundRole = "NEEDS"
                // Dùng role thay vì hard-code tên để hỗ trợ đa ngôn ngữ
                val needsFund = fundRepository.getFundByRole("NEEDS")
                if (needsFund == null) {
                    onError("Không tìm thấy quỹ nền tảng (NEEDS) để trích phần trăm.")
                    return@launch
                }
                if (needsFund.allocationPercent < percent) {
                    onError("Quỹ '${needsFund.name}' chỉ còn ${needsFund.allocationPercent}%, không đủ để trích $percent%.")
                    return@launch
                }

                fundRepository.updateFund(needsFund.copy(allocationPercent = needsFund.allocationPercent - percent))
                fundRepository.insertFund(
                    FundEntity(name = trimmedName, icon = icon, color = color, allocationPercent = percent, parentId = null)
                )
            } else {
                // Thêm quỹ con: dùng đúng % user nhập,
                // CHỈ báo lỗi nếu tổng quỹ con vượt quá % quỹ cha – không tự ý chia đều
                val parent = allFunds.find { it.id == parentId }
                if (parent == null) {
                    onError("Không tìm thấy quỹ gốc.")
                    return@launch
                }
                val currentChildren = allFunds.filter { it.parentId == parentId }
                val totalChildPercent = currentChildren.sumOf { it.allocationPercent.toDouble() }.toFloat()
                if (totalChildPercent + percent > parent.allocationPercent + 0.1f) {
                    val remaining = parent.allocationPercent - totalChildPercent
                    onError("Quỹ con vượt hạn mức. Quỹ '${parent.name}' còn ${String.format("%.1f", remaining)}% chưa phân bổ.")
                    return@launch
                }
                fundRepository.insertFund(
                    FundEntity(name = trimmedName, icon = icon, color = color, allocationPercent = percent, parentId = parentId)
                )
            }
            onSuccess()
        }
    }
}
