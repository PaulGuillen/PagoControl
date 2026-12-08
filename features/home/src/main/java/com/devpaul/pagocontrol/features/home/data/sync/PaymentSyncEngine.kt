package com.devpaul.pagocontrol.features.home.data.sync

import com.devpaul.pagocontrol.features.home.data.datasource.remote.PaymentCloudStore

internal class PaymentSyncEngine(
    private val local: PaymentSyncLocalStore,
    private val cloud: PaymentCloudStore,
    private val isCurrentOwner: (String) -> Boolean,
    private val onStage: (String) -> Unit = {},
) {
    suspend fun sync(ownerId: String, checkRemote: Boolean) {
        checkOwner(ownerId)
        onStage("prepare_local")
        local.prepare(ownerId)
        onStage("verify_cloud_access")
        cloud.verifyAccess(ownerId)
        checkOwner(ownerId)
        onStage("read_local_checkpoint")
        if (checkRemote || !local.checkpoint(ownerId).initialDownloadComplete) {
            onStage("read_remote_revision")
            pull(ownerId = ownerId, through = cloud.head(ownerId))
            checkOwner(ownerId)
            onStage("complete_initial_download")
            local.complete(ownerId)
        }
        while (true) {
            checkOwner(ownerId)
            onStage("read_pending_writes")
            val pending = local.pending(ownerId)
            if (pending.isEmpty()) return
            onStage("upload_payments")
            val result = cloud.save(ownerId = ownerId, rows = pending)
            checkOwner(ownerId)
            onStage("validate_upload_response")
            require(result.rows.size == pending.size)
            onStage("acknowledge_local_writes")
            pending.zip(result.rows)
                .forEach { (sent, remote) -> local.acknowledge(sent = sent, remote = remote) }
            onStage("read_local_checkpoint")
            val checkpoint = local.checkpoint(ownerId)
            if (checkpoint.revision == result.baseRevision) {
                // All intervening revisions were ours: acknowledge without downloading our writes again.
                onStage("advance_local_checkpoint")
                local.applyPage(ownerId = ownerId, rows = emptyList(), revision = result.revision)
            } else {
                pull(ownerId = ownerId, through = result.revision)
            }
        }
    }

    private suspend fun pull(ownerId: String, through: Long) {
        while (true) {
            checkOwner(ownerId)
            onStage("read_local_checkpoint")
            val after = local.checkpoint(ownerId).revision
            if (after >= through) return
            onStage("download_payments")
            val page =
                cloud.changes(ownerId = ownerId, after = after, through = through, limit = 100)
            checkOwner(ownerId)
            onStage("validate_download_response")
            require(page.size <= 100 && page.all { it.ownerId == ownerId && it.remoteRevision > after && it.remoteRevision <= through })
            require(
                page.zipWithNext()
                    .all { (first, second) -> first.remoteRevision < second.remoteRevision })
            // Revisions overwritten while paginating may be absent; a later sync fetches their newer revision.
            val revision = if (page.size < 100) through else page.last().remoteRevision
            onStage("apply_download_to_local")
            local.applyPage(ownerId = ownerId, rows = page, revision = revision)
        }
    }

    private fun checkOwner(ownerId: String) = check(isCurrentOwner(ownerId)) { "Account changed" }
}
