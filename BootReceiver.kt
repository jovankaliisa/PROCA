package com.proca.mdm.mdm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.proca.mdm.MainActivity
import com.proca.mdm.data.MdmStorage

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            val storage = MdmStorage(context)
            ChromePolicyManager(context).applyPolicy(storage.getPolicy())
            val launch = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(launch)
        }
    }
}
