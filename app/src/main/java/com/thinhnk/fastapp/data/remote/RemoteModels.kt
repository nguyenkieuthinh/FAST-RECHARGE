package com.thinhnk.fastapp.data.remote

/** Bản ghi đánh giá trạm trên Firestore. */
data class ReviewDoc(
    val id: String = "",
    val stationId: String = "",
    val uid: String = "",
    val userName: String = "",
    val stars: Int = 0,
    val comment: String = "",
    val status: String = "visible",
    val createdAt: Long = 0L,
)

/** Bản ghi báo lỗi trạm. */
data class ReportDoc(
    val id: String = "",
    val stationId: String = "",
    val uid: String = "",
    val type: String = "",
    val note: String = "",
    val status: String = "new",
    val createdAt: Long = 0L,
)

/** Trạm do người dùng đóng góp, chờ admin duyệt. */
data class ContributionDoc(
    val id: String = "",
    val uid: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val operator: String = "",
    val powers: String = "",
    val ports: Int = 0,
    val note: String = "",
    val status: String = "pending",
    val reason: String = "",
    val createdAt: Long = 0L,
)

/** Hồ sơ người dùng. */
data class UserDoc(
    val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "user",
    val disabled: Boolean = false,
    val createdAt: Long = 0L,
)
