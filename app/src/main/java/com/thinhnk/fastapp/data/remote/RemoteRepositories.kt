package com.thinhnk.fastapp.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.thinhnk.fastapp.data.DEFAULT_LIST_ID
import com.thinhnk.fastapp.data.SavedDao
import com.thinhnk.fastapp.data.SavedItemEntity
import com.thinhnk.fastapp.data.SavedListEntity
import com.thinhnk.fastapp.data.StationDao
import com.thinhnk.fastapp.data.StationEntity
import com.thinhnk.fastapp.data.ensureDefaultList
import kotlinx.coroutines.tasks.await

private fun FirebaseFirestore.userDoc(uid: String) = collection("users").document(uid)

/** Đồng bộ danh sách trạm đã lưu giữa Room (cache) và Firestore. */
class SavedRemoteRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    suspend fun pull(uid: String, dao: SavedDao) {
        dao.ensureDefaultList()
        val user = firestore.userDoc(uid)

        user.collection("lists").get().await().documents.forEach { doc ->
            dao.insertList(
                SavedListEntity(
                    id = doc.id,
                    name = doc.getString("name") ?: "Danh sách",
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                ),
            )
        }

        user.collection("saved").get().await().documents.forEach { doc ->
            val savedListId = doc.getString("listId") ?: DEFAULT_LIST_ID
            val effectiveListId = if (dao.findList(savedListId) == null) DEFAULT_LIST_ID else savedListId
            dao.addItem(
                SavedItemEntity(
                    listId = effectiveListId,
                    stationId = doc.id,
                    addedAt = doc.getLong("addedAt") ?: System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun save(uid: String, listId: String, listName: String, stationId: String) {
        firestore.userDoc(uid).collection("saved").document(stationId).set(
            mapOf(
                "listId" to listId,
                "listName" to listName,
                "addedAt" to System.currentTimeMillis(),
            ),
        ).await()
    }

    suspend fun remove(uid: String, stationId: String) {
        firestore.userDoc(uid).collection("saved").document(stationId).delete().await()
    }

    suspend fun saveList(uid: String, listId: String, name: String, createdAt: Long) {
        firestore.userDoc(uid).collection("lists").document(listId).set(
            mapOf("name" to name, "createdAt" to createdAt),
        ).await()
    }

    suspend fun renameList(uid: String, listId: String, name: String) {
        firestore.userDoc(uid).collection("lists").document(listId).update("name", name).await()
    }

    suspend fun deleteList(uid: String, listId: String) {
        val user = firestore.userDoc(uid)
        val items = user.collection("saved").whereEqualTo("listId", listId).get().await()
        val batch = firestore.batch()
        items.documents.forEach { batch.delete(it.reference) }
        batch.delete(user.collection("lists").document(listId))
        batch.commit().await()
    }
}

/** Nhận các thay đổi trạm do admin ghi lên Firestore và gộp vào Room. */
class StationRemoteRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    suspend fun pullChanges(since: Long, dao: StationDao): Int {
        val snapshot = firestore.collection("stations")
            .whereGreaterThan("updatedAt", since)
            .limit(500)
            .get()
            .await()

        var changed = 0
        snapshot.documents.forEach { doc ->
            val status = doc.getString("status") ?: "active"
            if (status == "hidden") {
                dao.deleteById(doc.id)
            } else {
                val ports = (doc.getLong("ports") ?: 0L).toInt()
                dao.upsert(
                    StationEntity(
                        id = doc.id,
                        name = doc.getString("name") ?: "Trạm sạc",
                        address = doc.getString("address") ?: "",
                        lat = doc.getDouble("lat") ?: 0.0,
                        lng = doc.getDouble("lng") ?: 0.0,
                        operator = doc.getString("operator") ?: "",
                        powers = doc.getString("powers") ?: "",
                        powerPorts = doc.getString("powerPorts") ?: "",
                        ports = ports,
                        status = status,
                        openHours = doc.getString("openHours") ?: "",
                        updatedAt = doc.getString("sourceUpdatedAt") ?: "",
                        source = doc.getString("source") ?: "admin",
                        remoteUpdatedAt = doc.getLong("updatedAt") ?: 0L,
                    ),
                )
            }
            changed++
        }
        return changed
    }

    suspend fun upsert(station: StationEntity) {
        firestore.collection("stations").document(station.id).set(stationMap(station)).await()
    }

    suspend fun hide(id: String) {
        firestore.collection("stations").document(id).set(
            mapOf(
                "status" to "hidden",
                "updatedAt" to System.currentTimeMillis(),
            ),
            com.google.firebase.firestore.SetOptions.merge(),
        ).await()
    }

    private fun stationMap(station: StationEntity): Map<String, Any> = mapOf(
        "name" to station.name,
        "address" to station.address,
        "lat" to station.lat,
        "lng" to station.lng,
        "operator" to station.operator,
        "powers" to station.powers,
        "powerPorts" to station.powerPorts,
        "ports" to station.ports,
        "status" to station.status,
        "openHours" to station.openHours,
        "sourceUpdatedAt" to station.updatedAt,
        "source" to station.source,
        "updatedAt" to System.currentTimeMillis(),
    )
}

/** Đánh giá trạm. */
class ReviewRemoteRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    suspend fun add(stationId: String, uid: String, userName: String, stars: Int, comment: String): String {
        val ref = firestore.collection("reviews").document()
        ref.set(
            mapOf(
                "stationId" to stationId,
                "uid" to uid,
                "userName" to userName,
                "stars" to stars,
                "comment" to comment,
                "status" to "visible",
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
        return ref.id
    }

    suspend fun listForStation(stationId: String): List<ReviewDoc> =
        firestore.collection("reviews")
            .whereEqualTo("stationId", stationId)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ReviewDoc::class.java)?.copy(id = it.id) }
            .sortedByDescending { it.createdAt }

    suspend fun listMine(uid: String): List<ReviewDoc> =
        firestore.collection("reviews")
            .whereEqualTo("uid", uid)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ReviewDoc::class.java)?.copy(id = it.id) }
            .sortedByDescending { it.createdAt }

    suspend fun get(id: String): ReviewDoc? =
        firestore.collection("reviews").document(id).get().await()
            .let { if (it.exists()) it.toObject(ReviewDoc::class.java)?.copy(id = it.id) else null }

    suspend fun update(id: String, stars: Int, comment: String) {
        firestore.collection("reviews").document(id).update(
            mapOf("stars" to stars, "comment" to comment, "updatedAt" to System.currentTimeMillis()),
        ).await()
    }

    suspend fun delete(id: String) {
        firestore.collection("reviews").document(id).delete().await()
    }
}

/** Báo lỗi trạm. */
class ReportRemoteRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    suspend fun add(stationId: String, uid: String, type: String, note: String): String {
        val ref = firestore.collection("reports").document()
        ref.set(
            mapOf(
                "stationId" to stationId,
                "uid" to uid,
                "type" to type,
                "note" to note,
                "status" to "new",
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
        return ref.id
    }

    suspend fun listMine(uid: String): List<ReportDoc> =
        firestore.collection("reports")
            .whereEqualTo("uid", uid)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ReportDoc::class.java)?.copy(id = it.id) }
            .sortedByDescending { it.createdAt }

    suspend fun listAll(): List<ReportDoc> =
        firestore.collection("reports")
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ReportDoc::class.java)?.copy(id = it.id) }
            .sortedByDescending { it.createdAt }

    suspend fun get(id: String): ReportDoc? =
        firestore.collection("reports").document(id).get().await()
            .let { if (it.exists()) it.toObject(ReportDoc::class.java)?.copy(id = it.id) else null }

    suspend fun updateStatus(id: String, status: String) {
        firestore.collection("reports").document(id).update("status", status).await()
    }
}

/** Trạm do người dùng đóng góp. */
class ContributionRemoteRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    suspend fun add(
        uid: String,
        name: String,
        address: String,
        lat: Double,
        lng: Double,
        operator: String,
        powers: String,
        ports: Int,
        note: String,
    ): String {
        val ref = firestore.collection("contributions").document()
        ref.set(
            mapOf(
                "uid" to uid,
                "name" to name,
                "address" to address,
                "lat" to lat,
                "lng" to lng,
                "operator" to operator,
                "powers" to powers,
                "ports" to ports,
                "note" to note,
                "status" to "pending",
                "reason" to "",
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
        return ref.id
    }

    suspend fun listMine(uid: String): List<ContributionDoc> =
        firestore.collection("contributions")
            .whereEqualTo("uid", uid)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ContributionDoc::class.java)?.copy(id = it.id) }
            .sortedByDescending { it.createdAt }

    suspend fun listAll(): List<ContributionDoc> =
        firestore.collection("contributions")
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(ContributionDoc::class.java)?.copy(id = it.id) }
            .sortedByDescending { it.createdAt }

    suspend fun get(id: String): ContributionDoc? =
        firestore.collection("contributions").document(id).get().await()
            .let { if (it.exists()) it.toObject(ContributionDoc::class.java)?.copy(id = it.id) else null }

    suspend fun updateStatus(id: String, status: String, reason: String = "") {
        firestore.collection("contributions").document(id).update(
            mapOf("status" to status, "reason" to reason),
        ).await()
    }
}

/** Người dùng và phân quyền. */
class UserRemoteRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    suspend fun listUsers(): List<UserDoc> =
        firestore.collection("users")
            .get()
            .await()
            .documents
            .mapNotNull { doc ->
                UserDoc(
                    id = doc.id,
                    email = doc.getString("email") ?: "",
                    displayName = doc.getString("displayName") ?: "",
                    role = doc.getString("role") ?: "user",
                    disabled = doc.getBoolean("disabled") ?: false,
                    createdAt = 0L,
                )
            }
            .sortedBy { it.email }

    suspend fun getRole(uid: String): String =
        firestore.collection("users").document(uid).get().await()
            .getString("role") ?: "user"

    suspend fun updateRole(uid: String, role: String) {
        firestore.collection("users").document(uid).update("role", role).await()
    }

    suspend fun setDisabled(uid: String, disabled: Boolean) {
        firestore.collection("users").document(uid).update("disabled", disabled).await()
    }

    suspend fun updateDisplayName(uid: String, name: String) {
        firestore.collection("users").document(uid).update(
            mapOf("displayName" to name, "updatedAt" to System.currentTimeMillis()),
        ).await()
    }
}
