// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.syns369.opencycle

import android.app.Application
import io.github.syns369.opencycle.crypto.KeystoreWrap
import io.github.syns369.opencycle.data.Db
import io.github.syns369.opencycle.data.Repository
import io.github.syns369.opencycle.data.Vault

/** Holds the process-wide singletons: one Db, one KeystoreWrap (its lock is per instance). */
class OpenCycleApp : Application() {
    val db: Db by lazy { Db(this) }
    val keystore: KeystoreWrap by lazy { KeystoreWrap() }
    val vault: Vault by lazy { Vault(this, db, keystore) }
    val repository: Repository by lazy { Repository(db, vault) }
}
