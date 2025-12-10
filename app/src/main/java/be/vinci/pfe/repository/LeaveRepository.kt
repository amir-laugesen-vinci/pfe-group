package be.vinci.pfe.repository

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import be.vinci.pfe.db.dao.LeaveDao
import be.vinci.pfe.db.entity.LeaveEntity
import be.vinci.pfe.db.entity.SyncStatus
import be.vinci.pfe.model.LeaveChange
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.mapper.toDto
import be.vinci.pfe.model.mapper.toEntity
import be.vinci.pfe.network.NetworkMonitor
import be.vinci.pfe.network.NetworkStatus
import be.vinci.pfe.model.dto.SubordinateDto
import be.vinci.pfe.service.api.EmployeeApiService
import be.vinci.pfe.service.api.LeaveApiService
import be.vinci.pfe.worker.SyncLeavesWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LeaveRepository(
    private val leaveApiService: LeaveApiService,
    private val authRepository: AuthRepository,
    private val employeeApiService: EmployeeApiService,
    private val profileRepository: ProfileRepository,
    private val networkMonitor: NetworkMonitor,
    private val leaveDao: LeaveDao,
    private val context: Context
) {
    private fun scheduleBackgroundSync(context: Context) {
        // Contrainte : Il faut impérativement du réseau
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Requête unique
        val syncRequest = OneTimeWorkRequestBuilder<SyncLeavesWorker>()
            .setConstraints(constraints)
            .build()

        // On l'ajoute à la file d'attente (UniqueWork pour éviter les doublons si on spamme)
        WorkManager.getInstance(context)
            .enqueue(syncRequest)
    }

    /**
     * Récupère (uid, password) depuis le stockage sécurisé.
     * Lève une erreur si l'utilisateur n'est pas connecté.
     */
    private fun requireAuth(): Pair<Int, String> {
        val session = authRepository.getCurrentSession()
            ?: error("Utilisateur non connecté (aucune session en local)")

        val password = authRepository.getStoredPassword()
            ?: error("Mot de passe manquant dans le stockage sécurisé")

        return session.uid to password
    }

    /**
     * Tous les congés.
     */
    suspend fun getAllLeaves(): List<LeaveDto> {
        val (uid, password) = requireAuth()
        return leaveApiService.getAllLeaves(
            uid = uid,
            password = password
        )
    }

    /**
     * Observe les congés d'un employé via Flow.
     * L'UI sera mise à jour automatiquement à chaque changement dans la DB (Sync ou Création locale).
     */
    fun getLeavesFlow(employeeId: Int): Flow<List<LeaveDto>> {
        return leaveDao.getLeavesByEmployee(employeeId).map { entities ->
            entities.map { it.toDto() }
        }
    }

    suspend fun refreshLeaves(employeeId: Int) {
        if (networkMonitor.currentStatus() != NetworkStatus.AVAILABLE) return

        try {
            val (uid, password) = requireAuth()

            val remoteLeaves = leaveApiService.getLeavesByEmployee(
                uid = uid,
                password = password,
                employeeId = employeeId
            )

            // 3. Convertir en entités locales (SyncStatus = SYNCED par défaut via le mapper)
            val newEntities = remoteLeaves.map { it.toEntity() }

            leaveDao.deleteByStatus(SyncStatus.SYNCED)

            leaveDao.insertOrUpdate(newEntities)

        } catch (e: Exception) {
            Log.e("Sync", "Erreur lors du rafraîchissement des congés", e)
        }
    }

    /**
     * Congés d'un employé (hr.employee.id).
     */
    suspend fun getLeavesByEmployee(employeeId: Int): List<LeaveDto> {
        val (uid, password) = requireAuth()
        return leaveApiService.getLeavesByEmployee(
            uid = uid,
            password = password,
            employeeId = employeeId
        )
    }

    /**
     * Met à jour un congé.
     * Exemple : modifier dates, type de congé, titre, etc.
     */
    suspend fun updateLeave(
        leaveId: Int,
        employeeId: Int? = null,
        typeId: Int? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
        name: String? = null,
        department: String? = null
    ): Boolean {
        val (uid, password) = requireAuth()

        return leaveApiService.updateLeave(
            uid = uid,
            password = password,
            leaveId = leaveId,
            employeeId = employeeId,
            typeId = typeId,
            dateFrom = dateFrom,
            dateTo = dateTo,
            name = name,
            department = department
        )
    }

    /**
     * Récupère les membres de l'équipe (Subordonnés).
     */
    //Je l'ai mis sous cette forme suite à des crashs de l'API Odoo.
    suspend fun getSubordinates(managerId: Int): List<SubordinateDto>? {
        val (uid, password) = requireAuth()
        Log.d("mylog", "FETCHING SUBORDINATES")
        return  employeeApiService.fetchMySubordinates(
            myEmpId = managerId,
            uid = uid,
            password = password
        )
    }


    suspend fun approveLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.approveLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    suspend fun refuseLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.refuseLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    suspend fun cancelLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.cancelLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    suspend fun deleteLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.deleteLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    /**
     * Crée un nouveau congé et renvoie son id.
     */
    suspend fun createLeave(
        employeeId: Int,
        typeId: Int,
        dateFrom: String,
        dateTo: String,
        name: String
    ) {
        // A. Création de l'objet local (ID Local auto-généré, RemoteID null)
        val localLeave = LeaveEntity(
            localId = 0, // Laisser Room générer l'ID
            remoteId = null,
            employeeId = employeeId,
            employeeName = null, // On pourra le compléter si besoin via un join ou autre repo
            typeId = typeId,
            typeName = null,
            state = "confirm", // Statut par défaut "En attente" (nom technique Odoo souvent 'confirm')
            dateFrom = dateFrom,
            dateTo = dateTo,
            numberOfDays = 0.0, // Sera calculé par Odoo au retour
            name = name,
            department = null,
            totalAlloc = 0,
            remainingAlloc = 0,
            syncStatus = SyncStatus.TO_ADD, // IMPORTANT : Marqué pour envoi
            canApprove = false,
            canRefuse = false,
            canValidate = false
        )

        // B. Sauvegarde immédiate en DB -> L'UI affiche le congé tout de suite
        val newLocalId = leaveDao.insertOrUpdate(localLeave)

        // C. Tentative d'envoi immédiat (Best Effort)
        if (networkMonitor.currentStatus() == NetworkStatus.AVAILABLE) {
            try {
                val (uid, password) = requireAuth()
                val odooId = leaveApiService.createLeave(
                    uid = uid,
                    password = password,
                    employeeId = employeeId,
                    typeId = typeId,
                    dateFrom = dateFrom,
                    dateTo = dateTo,
                    name = name
                )

                if (odooId > 0) {
                    // Succès : On lie l'ID local à l'ID Odoo et on passe en SYNCED
                    leaveDao.confirmSync(newLocalId, odooId)
                }
            } catch (e: Exception) {
                scheduleBackgroundSync(context)
            }
        } else {
            scheduleBackgroundSync(context)
        }
    }

    /**
     * Parcourt tous les éléments en attente (TO_ADD) et tente de les envoyer.
     */
    suspend fun syncPendingLeaves() {
        // 1. Récupérer les éléments en attente
        val pendingLeaves = leaveDao.getLeavesBySyncStatus(SyncStatus.TO_ADD)

        if (pendingLeaves.isEmpty()) return

        val (uid, password) = requireAuth()

        // 2. Essayer d'envoyer chacun d'eux
        pendingLeaves.forEach { leave ->
            try {
                // Vérifications de sécurité (champs obligatoires)
                if (leave.employeeId != null && leave.typeId != null &&
                    leave.dateFrom != null && leave.dateTo != null) {

                    val odooId = leaveApiService.createLeave(
                        uid = uid,
                        password = password,
                        employeeId = leave.employeeId,
                        typeId = leave.typeId,
                        dateFrom = leave.dateFrom,
                        dateTo = leave.dateTo,
                        name = leave.name ?: ""
                    )

                    if (odooId > 0) {
                        leaveDao.confirmSync(leave.localId, odooId)
                    }
                }
            } catch (e: Exception) {
                Log.e("SyncWorker", "Erreur synchro congé localId=${leave.localId}", e)
                // On laisse l'exception courir ou on continue, dépend de la stratégie WorkManager
            }
        }
    }

    /**
     * Synchronise les congés d'un employé avec Odoo
     * ET retourne la liste des changements de statut détectés.
     * Utilisé par un Worker de polling pour les notifications.
     */
    suspend fun syncLeavesAndDetectStatusChanges(employeeId: Int): List<LeaveChange> {
        if (networkMonitor.currentStatus() != NetworkStatus.AVAILABLE) {
            return emptyList()
        }

        return try {
            val (uid, password) = requireAuth()

            val beforeEntities = leaveDao.getLeavesBySyncStatus(SyncStatus.SYNCED)
                .filter { it.employeeId == employeeId }

            val beforeByRemoteId: Map<Int, LeaveEntity> = beforeEntities
                .mapNotNull { entity ->
                    val remoteId = entity.remoteId
                    if (remoteId != null) remoteId to entity else null
                }
                .toMap()

            val remoteLeaves: List<LeaveDto> = leaveApiService.getLeavesByEmployee(
                uid = uid,
                password = password,
                employeeId = employeeId
            )

            val newEntities: List<LeaveEntity> = remoteLeaves.map { it.toEntity() }

            leaveDao.deleteByStatus(SyncStatus.SYNCED)
            leaveDao.insertOrUpdate(newEntities)

            val changes = mutableListOf<LeaveChange>()

            remoteLeaves.forEach { remoteDto ->
                val id = remoteDto.id
                val oldEntity = beforeByRemoteId[id]
                val oldState = oldEntity?.state
                val newState = remoteDto.state

                if (oldState != null && newState != null && oldState != newState) {
                    changes += LeaveChange(
                        leaveId = id,
                        oldState = oldState,
                        newState = newState,
                        employeeName = remoteDto.employeeName,
                        typeName = remoteDto.typeName
                    )
                }
            }

            changes
        } catch (e: Exception) {
            Log.e("LeaveRepository", "Erreur syncLeavesAndDetectStatusChanges", e)
            emptyList()
        }
    }
}


