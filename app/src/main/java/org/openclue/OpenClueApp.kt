// SPDX-License-Identifier: AGPL-3.0-or-later
package org.openclue

import android.app.Application
import org.openclue.crypto.KeystoreWrap
import org.openclue.data.Db
import org.openclue.data.Repository
import org.openclue.data.Vault

/** Holds the process-wide singletons: one Db, one KeystoreWrap (its lock is per instance). */
class OpenClueApp : Application() {
    val db: Db by lazy { Db(this) }
    val keystore: KeystoreWrap by lazy { KeystoreWrap() }
    val vault: Vault by lazy { Vault(this, db, keystore) }
    val repository: Repository by lazy { Repository(db, vault) }
}
