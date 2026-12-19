package com.example.myapp.data

data class SharedGroup(
    val id: String,
    val name: String,
    val ownerUid: String,
    val memberUids: List<String>,
    val ledgerUids: List<String> = emptyList(),
    // Tăng 1 sau mỗi lần ghi khoản chi/thanh toán; so sánh hai bản nhóm để biết sổ có đổi không
    val ledgerRev: Long = 0L,
    // Nhóm đã được đánh dấu đang xóa nhưng chưa xóa xong (do bị gián đoạn)
    val deleting: Boolean = false
) {
    val accountingOrder
        get() = (ledgerUids + memberUids).distinct()

    // Số lượng thành viên đã liên kết tài khoản
    val memberCount: Int
        get() = memberUids.size

    // Kiểm tra chủ nhóm
    fun isOwner(uid: String): Boolean {
        return ownerUid == uid
    }

    // Kiểm tra thành viên
    fun isMember(uid: String): Boolean {
        return uid in memberUids
    }

    companion object {
        fun fromDocument(
            id: String,
            fields: Map<String, Any?>
        ): SharedGroup {

            require(id.isNotBlank()) {
                "ID nhóm không hợp lệ"
            }

            val name = (fields["name"] as? String)
                ?.trim()
                .orEmpty()

            val ownerUid = fields["ownerUid"] as? String

            val rawMembers = fields["memberUids"] as? List<*>

            require(name.isNotBlank()) {
                "Tên nhóm không hợp lệ"
            }

            require(!ownerUid.isNullOrBlank()) {
                "Không tìm thấy chủ nhóm"
            }

            require(!rawMembers.isNullOrEmpty()) {
                "Danh sách thành viên trống"
            }

            val members = rawMembers.map { value ->

                require(value is String && value.isNotBlank()) {
                    "UID thành viên không hợp lệ"
                }

                value
            }

            require(members.distinct().size == members.size) {
                "UID thành viên bị trùng"
            }

            require(ownerUid in members) {
                "Chủ nhóm phải thuộc danh sách thành viên"
            }

            return SharedGroup(
                id = id,
                name = name,
                ownerUid = ownerUid,
                memberUids = members,
                ledgerUids = (fields["ledgerUids"] as? List<*>)?.map { it as String }.orEmpty(),
                ledgerRev = (fields["ledgerRev"] as? Number)?.toLong() ?: 0L,
                deleting = fields["deletingAt"] != null
            )
        }
    }
}