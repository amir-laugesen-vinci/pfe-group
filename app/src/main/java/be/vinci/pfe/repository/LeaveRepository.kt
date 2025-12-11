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
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        var leaves: List<LeaveDto>
        if (isOnline) {
            leaves = leaveApiService.getAllLeaves(
                uid = uid,
                password = password
            )
            leaveDao.deleteByStatus(SyncStatus.SYNCED)
            leaveDao.insertOrUpdate(leaves.map { it.toEntity() })
        } else {
            leaves = leaveDao.getAllLeaves().map { it.toDto() }
        }
        return leaves
    }

    /**
     * Observe les congés d'un employé via Flow.
     * L'UI sera mise à jour automatiquement à chaque changement dans la DB (Sync ou Création locale).
     */
    fun getLeavesFlow(employeeId: Int): Flow<List<LeaveDto>> {
            return leaveDao.getLeavesByEmployeeFlow(employeeId).map { entities ->
            entities.map { it.toDto() }
        }
    }

    fun getAllLeavesFlow(): Flow<List<LeaveDto>> =
        leaveDao.getAllLeavesFlow().map { entities ->
            entities.map { it.toDto() }
        }

    suspend fun refreshLeaves(employeeId: Int) {
        if (networkMonitor.currentStatus() != NetworkStatus.AVAILABLE) return

        try {
            val (uid, password) = requireAuth()

            val remoteLeaves = leaveApiService.getAllLeaves(
                uid = uid,
                password = password,
//                employeeId = employeeId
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
        // On réutilise getAllLeaves(), qui :
        //  - va chercher sur l'API + met à jour la DB si on est en ligne
        //  - lit uniquement la DB si on est hors ligne
        val allLeaves = getAllLeaves()

        // On ne garde que les congés de l'employé demandé
        return allLeaves.filter { it.employeeId == employeeId }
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
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        if (isOnline) {
            return leaveApiService.approveLeave(
                uid = uid,
                password = password,
                leaveId = leaveId
            )
        } else {
            leaveDao.approveLeaveOffline(leaveId)
            scheduleBackgroundSync(context)
            return true
        }
        return false
    }

    suspend fun validateLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        if (isOnline) {
            return leaveApiService.validateLeave(
                uid = uid,
                password = password,
                leaveId = leaveId
            )
        } else {
            leaveDao.approveLeaveOffline(leaveId)
            scheduleBackgroundSync(context)
            return true
        }
        return false
    }

    suspend fun refuseLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        if (isOnline) {
            return leaveApiService.refuseLeave(
                uid = uid,
                password = password,
                leaveId = leaveId
            )
        } else {
            leaveDao.refuseLeaveOffline(leaveId)
            scheduleBackgroundSync(context)
            return true
        }
        return false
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
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE

        if (!isOnline) {
            // Pas de réseau → on ne fait rien, on laissera la VM afficher un message
            return false
        }

        val success = leaveApiService.deleteLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )

        if (success) {
            // On enlève aussi localement pour que l'UI reflète bien la suppression
            leaveDao.deleteByRemoteId(leaveId)
        }

        return success
    }


    /**
     * Crée un nouveau congé et renvoie son id.
     */
    suspend fun createLeave(
        employeeId: Int,
        typeId: Int,
        typeName: String,
        dateFrom: String,
        dateTo: String,
        name: String,
        isHalfDay: Boolean = false,
        halfDayPeriod: String? = null
    ) {
        // A. Création de l'objet local (ID Local auto-généré, RemoteID null)
        val localLeave = LeaveEntity(
            localId = 0, // Laisser Room générer l'ID
            remoteId = null,
            employeeId = employeeId,
            employeeName = null, // On pourra le compléter si besoin via un join ou autre repo
            typeId = typeId,
            typeName = typeName,
            state = "confirm", // Statut par défaut "En attente" (nom technique Odoo souvent 'confirm')
            dateFrom = dateFrom,
            dateTo = dateTo,
            numberOfDays = if (isHalfDay) 0.5 else 0.0, // Sera calculé par Odoo au retour
            name = name,
            department = null,
            totalAlloc = 0,
            remainingAlloc = 0,
            syncStatus = SyncStatus.TO_ADD, // IMPORTANT : Marqué pour envoi
            canApprove = false,
            canRefuse = false,
            canValidate = false,
            isHalfDay = isHalfDay,
            halfDayPeriod = halfDayPeriod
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
                    name = name,
                    isHalfDay = isHalfDay,       // Transmis à l'API
                    halfDayPeriod = halfDayPeriod // Transmis à l'API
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
        val leavesToApprove = leaveDao.getLeavesBySyncStatus(SyncStatus.TO_APPROVE)
        val leavesToRefuse = leaveDao.getLeavesBySyncStatus(SyncStatus.TO_REFUSE)
        val leavesToValidate = leaveDao.getLeavesBySyncStatus(SyncStatus.TO_VALIDATE)

        if (pendingLeaves.isEmpty() && leavesToApprove.isEmpty() && leavesToRefuse.isEmpty() && leavesToValidate.isEmpty()) return

        val (uid, password) = requireAuth()

        leavesToApprove.forEach { l ->
            try {
                if (l.remoteId == null) {
                    error("Could not approve : leave ${l.employeeName}'s leave (${l.name ?: "${l.dateFrom} - ${l.dateTo}"}) is not found, please contact the admin")
                }
                // Check if conflicting state
                val leaveInApi = leaveApiService.getLeaveById(uid, password, l.remoteId)
                if (l.state != leaveInApi.state){
                    // Update locally
                    leaveDao.updateState(leaveInApi.state?: "not_updated", leaveInApi.id)
                    error("Could not approve : ${l.employeeName}'s leave (${l.name ?: "${l.dateFrom} - ${l.dateTo}"}) has already been processed.")
                }

                val result = leaveApiService.approveLeave(uid, password, l.remoteId)
                if (result) {
                    // Update local leave state
                    val newLeave = leaveApiService.getLeaveById(uid, password, l.remoteId)
                    leaveDao.updateState(newLeave.state ?: "not_updated", newLeave.id)
                    leaveDao.confirmSync(l.localId, l.remoteId)
                } else {
                    error("Could not approve the leave ${l.remoteId}, please contact the admin")
                }
            } catch(e: Exception) {
                error(e)
            }
        }

        leavesToRefuse.forEach { l ->
            try {
                if (l.remoteId == null){
                    error("Could not refuse : leave ${l.employeeName}'s leave (${l.name ?: "${l.dateFrom} - ${l.dateTo}"}) is not found, please contact the admin")
                }
                val result = leaveApiService.refuseLeave(uid, password, l.remoteId)
                // Check if conflicting state
                val leaveInApi = leaveApiService.getLeaveById(uid, password, l.remoteId)
                if (l.state != leaveInApi.state){
                    leaveDao.updateState(leaveInApi.state?: "not_updated", leaveInApi.id)
                    error("Could not refuse : ${l.employeeName}'s leave (${l.name ?: "${l.dateFrom} - ${l.dateTo}"}) has already been processed.")
                }
                if (result) {
                    val newLeave = leaveApiService.getLeaveById(uid, password, l.remoteId)
                    leaveDao.updateState(newLeave.state ?: "not_updated", newLeave.id)
                    leaveDao.confirmSync(l.localId, l.remoteId)
                } else {
                    error("Could not approve the leave ${l.remoteId}, please contact the admin")
                }
            } catch(e: Exception) {
                error(e)
            }
        }

        leavesToValidate.forEach { l ->
            try {
                if (l.remoteId == null) {
                    error("Could not validate : leave ${l.employeeName}'s leave (${l.name ?: "${l.dateFrom} - ${l.dateTo}"}) is not found, please contact the admin")
                }
                // Check if conflicting state
                val leaveInApi = leaveApiService.getLeaveById(uid, password, l.remoteId)
                if (l.state != leaveInApi.state){
                    // Update locally
                    leaveDao.updateState(leaveInApi.state?: "not_updated", leaveInApi.id)
                    error("Could not validate : ${l.employeeName}'s leave (${l.name ?: "${l.dateFrom} - ${l.dateTo}"}) has already been processed.")
                }

                val result = leaveApiService.validateLeave(uid, password, l.remoteId)
                if (result) {
                    // Update local leave state
                    val newLeave = leaveApiService.getLeaveById(uid, password, l.remoteId)
                    leaveDao.updateState(newLeave.state ?: "not_updated", newLeave.id)
                    leaveDao.confirmSync(l.localId, l.remoteId)
                } else {
                    error("Could not validate the leave ${l.remoteId}, please contact the admin")
                }
            } catch(e: Exception) {
                error(e)
            }
        }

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
                        name = leave.name ?: "",
                        isHalfDay = leave.isHalfDay ?: false,
                        halfDayPeriod = leave.halfDayPeriod
                    )

                    if (odooId > 0) {
                        leaveDao.confirmSync(leave.localId, odooId)
                    }
                }
            } catch (e: Exception) {
                Log.e("SyncWorker", "Erreur synchro congé localId=${leave.localId}", e)
                // On laisse l'exception courir ou on continue, dépend de la stratégie WorkManager
                error("Your leave could not be added, please contact an admin")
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

//            val employee = profileRepository.getCurrentEmployee()
//            val role = employee?.role
//            var remoteLeaves: List<LeaveDto>
//            if (role == Role.MANAGER || role == Role.HR) {
//                remoteLeaves = leaveApiService.getAllLeaves(
//                        uid = uid,
//                password = password,
////                employeeId = employeeId
//                )
//            } else if(role == Role.LEAD) {
//                val subs = profileRepository.getMySubordinatesOffline()
//                val tempList: MutableList<LeaveDto>
//                subs.forEach {
//                    val employeeLeaves = leaveApiService.getLeavesByEmployee(uid, password, it.employeeId)
//                    employeeLeaves.forEach {
//                        empLeave
//                    }
//
//                }
//            }

            val oldLeaves : List<LeaveEntity> = leaveDao.getLeavesByEmployee(employeeId)

            val remoteLeaves: List<LeaveDto> = leaveApiService.getLeavesByEmployee(
                uid = uid,
                password = password,
                employeeId = employeeId
            )
            // TEST POUR EVITER LE CLIGNOTEMENT
            remoteLeaves.forEach { remoteLeave ->
                val old = oldLeaves.find{ l ->
                    l.remoteId == remoteLeave.id
                }
                if (old == null) {
                    // nouveau congé -> insert
                    leaveDao.insertOrUpdate(remoteLeave.toEntity())
                } else {
                    // congé déjà présent -> éventuellement comparer les champs (state, dates, etc.)
                    val updated: LeaveEntity = remoteLeave.toEntity().copy(
                        localId = old.localId,
                        remoteId = remoteLeave.id
                    ) // Copie l'entité reçue par le serveur complètement et définis le localId pour pouvoir update dans la db

                    val hasChanged =
                        old.state != remoteLeave.state ||
                        old.dateFrom != remoteLeave.dateFrom ||
                        old.dateTo != remoteLeave.dateTo ||
                        old.numberOfDays != remoteLeave.numberOfDays
                        //CHECK IF NEED OTHER FIELD CHECKS
                    if(hasChanged) {
                        leaveDao.insertOrUpdate(updated)
                    }
                }
            }

            val newEntities: List<LeaveEntity> = remoteLeaves.map { it.toEntity() }

            // leaveDao.deleteByStatus(SyncStatus.SYNCED) // TODO TO CHANGE AND ONLY DELETE THE ONES WE WANT TO
//            leaveDao.deleteByStatusForEmployee(SyncStatus.SYNCED, employeeId)
//            Log.d("mylog", "INSERTING AA ${newEntities.size} LEAVES IN DB ")
//            leaveDao.insertOrUpdate(newEntities)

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


