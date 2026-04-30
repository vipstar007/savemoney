package com.savemoney.app.ui.navigation

/**
 * Routes – Tập hợp tất cả các route hằng số dùng trong điều hướng Compose Navigation.
 *
 * Mỗi hằng số đại diện cho một màn hình (destination) trong app.
 * Các route có tham số sử dụng cú pháp `{paramName}` theo chuẩn Jetpack Navigation.
 *
 * ### Luồng điều hướng chính:
 * ```
 * ONBOARDING → INITIAL_BALANCE → HOME
 *                                ├── TRANSACTIONS → ADD_TRANSACTION
 *                                │                → EDIT_TRANSACTION/{id}
 *                                ├── FUNDS → FUND_DETAIL/{id}
 *                                │       → FUND_WIZARD
 *                                │       → SALARY_SETUP
 *                                ├── STRATEGY
 *                                ├── MARKET
 *                                ├── COMMUNITY → CREATE_POST
 *                                ├── STATISTICS
 *                                └── SETTINGS → PAYWALL
 *                                           → INITIAL_BALANCE/edit
 *                                           → MONTHLY_INCOME
 * ```
 */
object Routes {
    // ── Onboarding ─────────────────────────────────────────────────────────────
    /** Màn hình chào mừng – chọn ngôn ngữ lần đầu */
    const val ONBOARDING       = "onboarding"
    /** Màn hình nhập số dư ban đầu – hiện một lần duy nhất sau onboarding */
    const val INITIAL_BALANCE  = "initial_balance"

    // ── Bottom Navigation (4 tabs) ─────────────────────────────────────────────
    /** Dashboard chính – hiển thị số dư, biểu đồ, giao dịch gần đây */
    const val HOME             = "home"
    /** Danh sách tất cả giao dịch */
    const val TRANSACTIONS     = "transactions"
    /** Màn hình quản lý quỹ */
    const val FUNDS            = "funds"
    /** Hub khám phá: Market + Community + Strategy */
    const val EXPLORE          = "explore"
    /** Danh mục cổ phiếu – Portfolio screen */
    const val PORTFOLIO        = "portfolio"

    // ── Settings (accessible via icon in HomeScreen header) ────────────────────
    /** Cài đặt ứng dụng */
    const val SETTINGS         = "settings"

    // ── Sub-screens reachable from Explore tab ─────────────────────────────────
    /** Giá thị trường (xăng, điện...) */
    const val MARKET           = "market"
    /** Cộng đồng chia sẻ chiến thuật tiết kiệm */
    const val COMMUNITY        = "community"

    // ── Transactions ───────────────────────────────────────────────────────────
    /** Màn hình thêm giao dịch mới */
    const val ADD_TRANSACTION  = "add_transaction"
    /**
     * Màn hình sửa giao dịch theo ID.
     * NavArgument: `id` (Long) – ID của giao dịch cần sửa.
     */
    const val EDIT_TRANSACTION = "edit_transaction/{id}"

    // ── Funds ──────────────────────────────────────────────────────────────────
    /**
     * Chi tiết một quỹ cụ thể.
     * NavArgument: `id` (Long) – ID của quỹ.
     */
    const val FUND_DETAIL      = "fund_detail/{id}"
    /** Wizard hướng dẫn tạo quỹ lần đầu (phân bổ từ số dư ban đầu) */
    const val FUND_WIZARD      = "fund_wizard"
    /** Thiết lập lương tháng và tỷ lệ phân bổ vào các quỹ */
    const val SALARY_SETUP     = "salary_setup"

    // ── Community ──────────────────────────────────────────────────────────────
    /**
     * Chi tiết một bài đăng cộng đồng.
     * NavArgument: `id` (Long) – ID của bài đăng.
     */
    const val POST_DETAIL      = "post_detail/{id}"
    /** Tạo bài đăng chiến thuật mới */
    const val CREATE_POST      = "create_post"

    // ── Others ─────────────────────────────────────────────────────────────────
    /** Màn hình thống kê thu chi theo thời gian */
    const val STATISTICS       = "statistics"
    /** Màn hình chiến thuật tiết kiệm (50/30/20, phong bì...) */
    const val STRATEGY         = "strategy"
    /** Màn hình mua gói nâng cấp */
    const val PAYWALL          = "paywall"
    /** Thiết lập thu nhập cố định hàng tháng */
    const val MONTHLY_INCOME   = "monthly_income"
    /**
     * Chuyển tiền giữa hai quỹ.
     * NavArgument: `fromId` (Long, optional) – pre-fill quỹ nguồn từ FundDetailScreen.
     */
    const val TRANSFER_FUND    = "transfer_fund?fromId={fromId}"
}
